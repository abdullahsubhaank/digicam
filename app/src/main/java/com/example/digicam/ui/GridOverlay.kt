package com.example.digicam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.digicam.model.GridStyle

@Composable
fun GridOverlay(style: GridStyle, modifier: Modifier = Modifier) {
    if (style == GridStyle.OFF) return
    val lineColor = Color.White.copy(alpha = 0.55f)
    val strokeWidth = 1.2.dp

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val stroke = strokeWidth.toPx()
        when (style) {
            GridStyle.OFF -> Unit
            GridStyle.THIRDS -> {
                for (i in 1..2) {
                    val x = w * i / 3f
                    val y = h * i / 3f
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), stroke)
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), stroke)
                }
            }
            GridStyle.CROSSHAIR -> {
                val cx = w / 2f
                val cy = h / 2f
                drawLine(lineColor, Offset(0f, cy), Offset(w, cy), stroke)
                drawLine(lineColor, Offset(cx, 0f), Offset(cx, h), stroke)
                drawCircle(
                    color = lineColor,
                    radius = 12.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke)
                )
            }
        }
    }
}
