package com.example.digicam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.digicam.CameraViewModel
import com.example.digicam.model.FlashColor
import com.example.digicam.model.Preset

@Composable
fun BottomControls(vm: CameraViewModel, onOpenSettings: () -> Unit) {
    var openSlider by remember { mutableStateOf<String?>(null) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Quick slider, shown only when opened
        when (openSlider) {
            "flash" -> Slider(
                value = vm.flashStrength,
                onValueChange = { vm.flashStrength = it },
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            "grain" -> Slider(
                value = vm.grainStrength,
                onValueChange = { vm.grainStrength = it },
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        // Preset names
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            Preset.entries.forEach { preset ->
                TextButton(onClick = { vm.preset = preset }) {
                    Text(
                        text = preset.label,
                        color = if (vm.preset == preset) Color.White else Color.Gray
                    )
                }
            }
        }

        // Flash color dots, only when the Flash preset is active
        if (vm.preset == Preset.FLASH) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FlashColor.entries.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(c.argb))
                            .border(
                                width = if (vm.flashColor == c) 2.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { vm.flashColor = c }
                    )
                }
            }
        }

        // Bottom row: settings on the left, quick controls on the right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            if (vm.preset == Preset.FLASH) {
                TextButton(onClick = {
                    openSlider = if (openSlider == "flash") null else "flash"
                }) { Text("Flash", color = Color.White) }
            }
            TextButton(onClick = {
                openSlider = if (openSlider == "grain") null else "grain"
            }) { Text("Grain", color = Color.White) }
        }
    }
}
