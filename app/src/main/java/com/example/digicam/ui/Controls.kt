package com.example.digicam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.digicam.image.AutoFlash
import com.example.digicam.model.CameraUiState
import com.example.digicam.model.FlashColor
import com.example.digicam.model.Preset

private val Amber = Color(0xFFFFD24D)
private val PanelBg = Color(0x9914100C)
private val LabelColor = Color(0xFFE8DFC8)

@Composable
fun Controls(
    uiState: CameraUiState,
    onPresetSelect: (Preset) -> Unit,
    onAutoFlashToggle: (Boolean) -> Unit,
    onFlashColorSelect: (FlashColor) -> Unit,
    onFlashStrengthChange: (Float) -> Unit,
    onGrainStrengthChange: (Float) -> Unit,
    onGridCycle: () -> Unit,
    onShutterClick: () -> Unit,
    onSettingsClick: () -> Unit,
    hintVisible: Boolean,
    modifier: Modifier = Modifier
) {
    var showTune by remember { mutableStateOf(false) }
    val gridLabel = when (uiState.grid) {
        com.example.digicam.model.GridStyle.OFF -> "OFF"
        com.example.digicam.model.GridStyle.THIRDS -> "3x3"
        com.example.digicam.model.GridStyle.CROSSHAIR -> "+"
    }

    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DIGICAM",
                color = Amber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 2.sp
            )
            if (uiState.zoomRatio > 1.01f) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "%.1fx".format(uiState.zoomRatio),
                    color = LabelColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (uiState.autoFlash) Amber else PanelBg)
                    .clickable(onClick = { onAutoFlashToggle(!uiState.autoFlash) })
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (uiState.autoFlash) {
                        "AUTO ${AutoFlash.percent(uiState.autoFlashStrength)}"
                    } else {
                        "AUTO OFF"
                    },
                    color = if (uiState.autoFlash) Color(0xFF1A1712) else LabelColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(PanelBg)
                    .clickable(onClick = onGridCycle)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "GRID $gridLabel",
                    color = LabelColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = LabelColor
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (hintVisible) {
            Text(
                text = "TAP, SHUTTER, OR VOLUME TO SHOOT",
                color = LabelColor.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                textAlign = TextAlign.Center
            )
        }

        Surface(
            color = PanelBg,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .pointerInput(Unit) {
                    // Consume taps on the panel so they don't trigger a capture behind it.
                    detectTapGestures { }
                }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Preset.entries.forEach { preset ->
                        val selected = preset == uiState.preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Amber else Color(0x33FFFFFF))
                                .border(
                                    width = if (selected) 0.dp else 1.dp,
                                    color = Color(0x44FFFFFF),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(onClick = { onPresetSelect(preset) })
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label.uppercase(),
                                color = if (selected) Color(0xFF1A1712) else LabelColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (showTune) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FLASH",
                            color = LabelColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            modifier = Modifier.width(48.dp)
                        )
                        FlashColor.entries.forEach { color ->
                            val selected = color == uiState.effect.flashColor
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(color.rgb))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Amber else Color(0x66FFFFFF),
                                        shape = CircleShape
                                    )
                                    .clickable(onClick = { onFlashColorSelect(color) })
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                    }

                    SliderRow(
                        label = if (uiState.autoFlash) "AUTO" else "FLASH",
                        value = if (uiState.autoFlash) uiState.autoFlashStrength else uiState.effect.flashStrength,
                        onChange = onFlashStrengthChange
                    )
                    SliderRow(
                        label = "GRAIN",
                        value = uiState.effect.grainStrength,
                        onChange = onGrainStrengthChange
                    )
                }

                Box(modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Amber)
                            .border(3.dp, Color(0xFFF5EDD8), CircleShape)
                            .clickable(onClick = onShutterClick)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Take photo"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2A2118))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x33FFFFFF))
                            .clickable(onClick = { showTune = !showTune })
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (showTune) "LESS" else "TUNE",
                            color = if (showTune) Amber else LabelColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = LabelColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.width(48.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier
                .weight(1f)
                .height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = Amber,
                activeTrackColor = Amber,
                inactiveTrackColor = Color(0x55FFFFFF)
            )
        )
        Text(
            text = "${(value * 100).toInt()}%",
            color = LabelColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End
        )
    }
}
