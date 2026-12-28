package com.example.digicam.ui

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.util.Log
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.Surface
import androidx.compose.ui.geometry.Offset
import com.example.digicam.model.EffectParams
import kotlinx.coroutines.CompletableDeferred
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.hypot
import kotlin.math.min

private const val VERTEX_SHADER = """
attribute vec4 aPosition;
attribute vec2 aTexCoord;
uniform mat4 uTexMatrix;
uniform vec2 uQuadScale;
varying vec2 vTexCoord;
varying vec2 vDisplayUv;
void main() {
    // FIT_CENTER: shrink the quad so the whole 4:3 frame is shown, letterboxed, never cropped.
    gl_Position = vec4(aPosition.xy * uQuadScale, 0.0, 1.0);
    vDisplayUv = aTexCoord;
    vTexCoord = (uTexMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
}
"""

private const val FRAGMENT_SHADER = """
#extension GL_OES_EGL_image_external : require
precision mediump float;
uniform samplerExternalOES uTexture;
uniform vec2 uTexel;
uniform float uWarmth;
uniform float uContrast;
uniform float uSaturation;
uniform float uLift;
uniform vec3 uFlashColor;
uniform float uFlashStrength;
uniform float uGrainStrength;
uniform float uAberrationShift;
uniform float uSoftness;
uniform float uVignette;
uniform vec2 uFlashScale;
uniform vec2 uVignetteScale;
uniform float uSeed;
varying vec2 vTexCoord;
varying vec2 vDisplayUv;

// Sin-free hash: cheap on mobile GPUs; wrap coordinates to keep mediump precision.
float hash(vec2 p) {
    vec2 q = mod(p, 128.0) * 0.03125;
    vec3 p3 = fract(vec3(q.xyx) * 0.1031 + uSeed);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec3 grade(vec3 c) {
    c *= vec3(1.0 + 0.28 * uWarmth, 1.0 + 0.06 * uWarmth, max(0.5, 1.0 - 0.26 * uWarmth));
    float l = dot(c, vec3(0.213, 0.715, 0.072));
    c = mix(vec3(l), c, uSaturation);
    c = (c - 0.5) * uContrast + 0.5;
    c += uLift * 0.55;
    return clamp(c, 0.0, 1.0);
}

void main() {
    vec2 uv = vTexCoord;
    vec3 color = grade(texture2D(uTexture, uv).rgb);

    // Skip extra texture taps for subtle values; saved photos always get the full CPU pipeline.
    if (uSoftness > 0.15) {
        vec2 d = uTexel * (1.0 + 3.0 * uSoftness);
        vec3 blur = (
            texture2D(uTexture, uv + vec2(-d.x, 0.0)).rgb +
            texture2D(uTexture, uv + vec2( d.x, 0.0)).rgb +
            texture2D(uTexture, uv + vec2(0.0, -d.y)).rgb +
            texture2D(uTexture, uv + vec2(0.0,  d.y)).rgb
        ) * 0.25;
        color = mix(color, grade(blur), uSoftness);
    }

    if (uAberrationShift > 0.0015) {
        float r = texture2D(uTexture, uv + vec2(uAberrationShift, 0.0)).r;
        float b = texture2D(uTexture, uv - vec2(uAberrationShift, 0.0)).b;
        color.r = r;
        color.b = b;
        color = grade(color);
    }

    if (uFlashStrength > 0.001) {
        float d = clamp(length((vDisplayUv - vec2(0.5, 0.55)) * uFlashScale), 0.0, 1.0);
        float radial = mix(0.92, 0.42, smoothstep(0.0, 0.45, d)) * (1.0 - smoothstep(0.45, 1.0, d));
        vec3 flash = uFlashColor * clamp((radial + 0.16) * uFlashStrength, 0.0, 1.0);
        color = 1.0 - (1.0 - color) * (1.0 - flash);
    }

    if (uGrainStrength > 0.001) {
        float n = (hash(gl_FragCoord.xy) - 0.5) * uGrainStrength * 0.26;
        color += n;
    }

    if (uVignette > 0.001) {
        float edge = length((vDisplayUv - 0.5) * uVignetteScale);
        float shade = smoothstep(0.35, 0.72, edge) * 0.35 + smoothstep(0.72, 1.0, edge) * 0.65;
        color *= 1.0 - uVignette * 0.68 * clamp(shade, 0.0, 1.0);
    }

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
"""

// Standard GL quad: (0,0) at bottom-left, matching CameraX's SurfaceTexture transform matrix.
private val QUAD_VERTICES = floatArrayOf(
    -1f, -1f, 0f, 0f,
    1f, -1f, 1f, 0f,
    -1f, 1f, 0f, 1f,
    1f, 1f, 1f, 1f
)

/** GLSurfaceView that renders CameraX frames through the digicam look in real time. */
class DigicamGLView(
    context: Context,
    private val onInitError: (Throwable) -> Unit = {}
) : GLSurfaceView(context), GLSurfaceView.Renderer {

    /** Completes once the GL thread has created the camera input SurfaceTexture. */
    val surfaceReady = CompletableDeferred<Surface>()

    @Volatile
    private var effect: EffectParams = EffectParams()

    @Volatile
    private var frameWidth = 1

    @Volatile
    private var frameHeight = 1

    @Volatile
    private var viewWidth = 1

    @Volatile
    private var viewHeight = 1

    @Volatile
    private var quadScaleX = 1f

    @Volatile
    private var quadScaleY = 1f

    @Volatile
    private var frameAvailable = false

    private var surfaceTexture: SurfaceTexture? = null
    private var program = 0
    private var externalTextureId = 0
    private var vertexBufferId = 0
    private var vertexBuffer: FloatBuffer? = null
    private val texMatrix = FloatArray(16)
    private var uniforms = IntArray(0)
    private var loggedLayout = false

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(this)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun setEffectParams(params: EffectParams) {
        effect = params
        requestRender()
    }

    /** CameraX provides the display-oriented frame size when the preview surface is requested. */
    fun setFrameFormat(width: Int, height: Int) {
        frameWidth = width.coerceAtLeast(1)
        frameHeight = height.coerceAtLeast(1)
        requestRender()
    }

    /** Maps a point in view pixels to normalized [0..1] coordinates inside the visible frame. */
    fun normalizedFramePoint(x: Float, y: Float): Offset? {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return null
        val frameW = w * quadScaleX
        val frameH = h * quadScaleY
        val left = (w - frameW) / 2f
        val top = (h - frameH) / 2f
        val fx = (x - left) / frameW
        val fy = (y - top) / frameH
        return if (fx in 0f..1f && fy in 0f..1f) Offset(fx, fy) else null
    }

    fun release() {
        queueEvent {
            surfaceTexture?.release()
            surfaceTexture = null
            if (externalTextureId != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(externalTextureId), 0)
                externalTextureId = 0
            }
            if (vertexBufferId != 0) {
                GLES20.glDeleteBuffers(1, intArrayOf(vertexBufferId), 0)
                vertexBufferId = 0
            }
            if (program != 0) {
                GLES20.glDeleteProgram(program)
                program = 0
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
            initGl()
        } catch (t: Throwable) {
            surfaceReady.completeExceptionally(t)
            post { onInitError(t) }
        }
    }

    private fun initGl() {
        GLES20.glClearColor(0.08f, 0.06f, 0.05f, 1f)
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uniforms = intArrayOf(
            GLES20.glGetUniformLocation(program, "uTexMatrix"),
            GLES20.glGetUniformLocation(program, "uQuadScale"),
            GLES20.glGetUniformLocation(program, "uTexture"),
            GLES20.glGetUniformLocation(program, "uTexel"),
            GLES20.glGetUniformLocation(program, "uWarmth"),
            GLES20.glGetUniformLocation(program, "uContrast"),
            GLES20.glGetUniformLocation(program, "uSaturation"),
            GLES20.glGetUniformLocation(program, "uLift"),
            GLES20.glGetUniformLocation(program, "uFlashColor"),
            GLES20.glGetUniformLocation(program, "uFlashStrength"),
            GLES20.glGetUniformLocation(program, "uGrainStrength"),
            GLES20.glGetUniformLocation(program, "uAberrationShift"),
            GLES20.glGetUniformLocation(program, "uSoftness"),
            GLES20.glGetUniformLocation(program, "uVignette"),
            GLES20.glGetUniformLocation(program, "uFlashScale"),
            GLES20.glGetUniformLocation(program, "uVignetteScale"),
            GLES20.glGetUniformLocation(program, "uSeed")
        )

        vertexBuffer = ByteBuffer.allocateDirect(QUAD_VERTICES.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(QUAD_VERTICES)
                position(0)
            }
        val buffers = IntArray(1)
        GLES20.glGenBuffers(1, buffers, 0)
        vertexBufferId = buffers[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vertexBufferId)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertexBuffer!!.capacity() * 4,
            vertexBuffer,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        externalTextureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTextureId)
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )

        surfaceTexture?.release()
        surfaceTexture = SurfaceTexture(externalTextureId).apply {
            setOnFrameAvailableListener {
                frameAvailable = true
                requestRender()
            }
        }
        surfaceReady.complete(Surface(surfaceTexture))
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        requestRender()
    }

    override fun onDrawFrame(gl: GL10?) {
        val texture = surfaceTexture ?: return
        if (frameAvailable) {
            frameAvailable = false
            texture.updateTexImage()
        }
        texture.getTransformMatrix(texMatrix)

        val params = effect
        // CameraX's SurfaceRequest resolution is already in display orientation.
        val frameW = frameWidth
        val frameH = frameHeight
        val frameAspect = frameW.toFloat() / frameH
        val viewAspect = viewWidth.toFloat() / viewHeight
        // FIT_CENTER: the entire frame fits inside the view, centered, with letterbox bars.
        quadScaleX = min(1f, frameAspect / viewAspect)
        quadScaleY = min(1f, viewAspect / frameAspect)

        if (!loggedLayout) {
            loggedLayout = true
            Log.d(
                "DigicamGL",
                "frame=${frameWidth}x${frameHeight} view=${viewWidth}x${viewHeight} quad=$quadScaleX,$quadScaleY"
            )
        }

        val rgb = params.flashColor.rgb
        val red = ((rgb shr 16) and 0xFF) / 255f
        val green = ((rgb shr 8) and 0xFF) / 255f
        val blue = (rgb and 0xFF) / 255f

        val vw = viewWidth.toFloat()
        val vh = viewHeight.toFloat()
        val maxDim = maxOf(vw, vh)
        val flashScaleX = vw / (0.78f * maxDim)
        val flashScaleY = vh / (0.78f * maxDim)
        val halfDiag = 0.5f * hypot(vw, vh)
        val vignetteScaleX = vw / halfDiag
        val vignetteScaleY = vh / halfDiag
        val shiftPx = min(6f, params.aberration.coerceIn(0f, 1f) * min(frameW, frameH) * 0.004f)
        val aberrationShift = shiftPx / frameW

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uniforms[0], 1, false, texMatrix, 0)
        GLES20.glUniform2f(uniforms[1], quadScaleX, quadScaleY)
        GLES20.glUniform1i(uniforms[2], 0)
        GLES20.glUniform2f(uniforms[3], 1f / frameW, 1f / frameH)
        GLES20.glUniform1f(uniforms[4], params.warmth)
        GLES20.glUniform1f(uniforms[5], params.contrast)
        GLES20.glUniform1f(uniforms[6], params.saturation)
        GLES20.glUniform1f(uniforms[7], params.lift)
        GLES20.glUniform3f(uniforms[8], red, green, blue)
        GLES20.glUniform1f(uniforms[9], params.flashStrength)
        GLES20.glUniform1f(uniforms[10], params.grainStrength)
        GLES20.glUniform1f(uniforms[11], aberrationShift)
        GLES20.glUniform1f(uniforms[12], params.softness)
        GLES20.glUniform1f(uniforms[13], params.vignette)
        GLES20.glUniform2f(uniforms[14], flashScaleX, flashScaleY)
        GLES20.glUniform2f(uniforms[15], vignetteScaleX, vignetteScaleY)
        // Keep the seed in [0, 1) so the mediump hash cannot overflow on mobile GPUs.
        GLES20.glUniform1f(uniforms[16], (System.nanoTime() % 1_000_000L) / 1_000_000f)

        if (program == 0 || vertexBufferId == 0) return
        val position = GLES20.glGetAttribLocation(program, "aPosition")
        val texCoord = GLES20.glGetAttribLocation(program, "aTexCoord")
        if (position < 0 || texCoord < 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vertexBufferId)
        GLES20.glEnableVertexAttribArray(position)
        GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 16, 0)
        GLES20.glEnableVertexAttribArray(texCoord)
        GLES20.glVertexAttribPointer(texCoord, 2, GLES20.GL_FLOAT, false, 16, 8)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTextureId)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(position)
        GLES20.glDisableVertexAttribArray(texCoord)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        return GLES20.glCreateProgram().also { program ->
            GLES20.glAttachShader(program, vertex)
            GLES20.glAttachShader(program, fragment)
            GLES20.glLinkProgram(program)
            val linked = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
            if (linked[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(program)
                GLES20.glDeleteProgram(program)
                error("Shader link failed: $log")
            }
            GLES20.glDeleteShader(vertex)
            GLES20.glDeleteShader(fragment)
        }
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            error("Shader compile failed: $log")
        }
        return shader
    }
}
