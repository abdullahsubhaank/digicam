package com.example.digicam.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.digicam.CameraViewModel
import com.example.digicam.model.GridStyle

@Composable
fun SettingsScreen(vm: CameraViewModel, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("Back") }

        Text("Grid")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GridStyle.entries.forEach { style ->
                FilterChip(
                    selected = vm.gridStyle == style,
                    onClick = { vm.gridStyle = style },
                    label = { Text(style.label) }
                )
            }
        }

        Text("About")
        Text("Digicam is free and open source under GPL-3.0. No accounts, no ads, no tracking.")
    }
}
