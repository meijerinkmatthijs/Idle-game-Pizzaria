package com.example.idlegame

import androidx.compose.ui.window.ComposeUIViewController
import org.example.project.App

/**
 * iOS entry point.
 *
 * SwiftUI asks for this view controller. It wraps the same shared App() that
 * Android uses, so both platforms show the same game.
 */
fun MainViewController() = ComposeUIViewController { App() }
