package dev.zohaib.demo

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Entry point for the iOS app. Call IosAdKit.install(bridge) before this. */
fun MainViewController(): UIViewController = ComposeUIViewController { PlaygroundApp() }
