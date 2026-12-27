package com.example.digicam

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.digicam.ui.CameraScreen
import com.example.digicam.ui.theme.DigicamTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CameraViewModel by lazy {
        ViewModelProvider(this)[CameraViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DigicamTheme {
                CameraScreen(viewModel)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_CAMERA
        ) {
            viewModel.requestCapture()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
