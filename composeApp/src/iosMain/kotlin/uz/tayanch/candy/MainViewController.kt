package uz.tayanch.candy

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Entry point used by the Swift side (ContentView.swift). */
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
