package dev.ccsrasec.brcode.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.ccsrasec.brcode.android.ui.BrCodeApp
import dev.ccsrasec.brcode.android.ui.BrCodeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BrCodeTheme { BrCodeApp() }
        }
    }
}
