package com.example.digicam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.digicam.model.GridStyle

@Composable
fun GridOverlay(style: GridStyle, modifier: Modifier = Modifier) {
    if (style == GridStyle.OFF) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.35f)
        val stroke = 1.dp.toPx()
        val w = size.width
        val h = size.height

        when (style) {
            GridStyle.THIRDS -> {
                for (i in 1..2) {
                    drawLine(lineColor, Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), stroke)
                    drawLine(lineColor, Offset(0f, h * i / 3f), Offset(w, h * i / 3f), stroke)
                }
            }
            GridStyle.CROSSHAIR -> {
                drawLine(lineColor, Offset(w / 2f, 0f), Offset(w / 2f, h), stroke, StrokeCap.Butt)
                drawLine(lineColor, Offset(0f, h / 2f), Offset(w, h / 2f), stroke, StrokeCap.Butt)
            }
            GridStyle.OFF -> Unit
        }
    }
}
