package com.example.digicam.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Amber = Color(0xFFFFD24D)
private val Muted = Color(0xFFBFB6A2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    saveQuality: Int,
    onSaveQualityChange: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontFamily = FontFamily.Monospace) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text("SAVE QUALITY", color = Amber, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Slider(
                value = saveQuality.toFloat(),
                onValueChange = { onSaveQualityChange(it.toInt()) },
                valueRange = 60f..100f,
                colors = SliderDefaults.colors(thumbColor = Amber, activeTrackColor = Amber)
            )
            Text(
                text = "$saveQuality% JPEG — saved to Pictures/Digicam",
                color = Muted,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(32.dp))
            SectionTitle("ABOUT")
            Text(
                text = "Digicam 0.1.0\n" +
                    "An early-2000s compact camera for Android, minus the accounts, ads, and tracking.\n\n" +
                    "Tap the preview or press a volume key to shoot. Everything stays on your device.",
                color = MaterialTheme.colorScheme.onBackground,
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(28.dp))
            SectionTitle("LICENSE")
            Text(
                text = "GPL-3.0-only. Free software: you may use, study, modify, and redistribute it " +
                    "under the terms of the GNU General Public License version 3.\n" +
                    "Full license text: https://www.gnu.org/licenses/gpl-3.0.html",
                color = MaterialTheme.colorScheme.onBackground,
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(28.dp))
            SectionTitle("ACKNOWLEDGMENTS")
            Text(
                text = "Font and third-party asset licenses will be listed here once added.",
                color = Muted,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = Amber,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    )
}
