package com.marea.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        com.marea.android.features.chat.MareaProactive.scheduleNextIfEnabled(this)
        setContent {
            MareaApp()
        }
    }
}
