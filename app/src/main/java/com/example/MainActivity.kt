package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.navigation.NexoraAppRoot
import com.example.ui.theme.NexoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as NexoraApplication).container
        setContent {
            NexoraTheme(darkTheme = true) {
                NexoraAppRoot(container = appContainer)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        (application as NexoraApplication).container.playerManager.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            (application as NexoraApplication).container.playerManager.releasePlayer()
        }
    }
}
