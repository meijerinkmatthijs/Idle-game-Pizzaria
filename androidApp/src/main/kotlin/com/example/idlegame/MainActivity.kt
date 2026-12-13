package com.example.idlegame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.example.project.App

/**
 * Android entry point.
 *
 * The Android launcher opens this activity. It has no game code of its own:
 * it simply tells Compose to show the shared App() from the shared module.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Let the app draw behind the system bars (status/navigation bars).
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // setContent replaces the old XML screen system with Compose.
        setContent {
            App()
        }
    }
}

/**
 * Preview used by Android Studio's design panel.
 * It is not part of the real app.
 */
@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
