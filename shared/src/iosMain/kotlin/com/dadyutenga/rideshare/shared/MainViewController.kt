package com.dadyutenga.rideshare.shared

import androidx.compose.ui.window.ComposeUIViewController

/**
 * iOS entry point: creates the view controller that hosts the shared Compose UI.
 * The iOS app (iosApp Xcode project) instantiates this via `MainViewController()`.
 */
fun MainViewController() = ComposeUIViewController { App() }
