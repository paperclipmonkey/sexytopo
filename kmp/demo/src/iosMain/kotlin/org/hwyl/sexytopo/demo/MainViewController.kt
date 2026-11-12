package org.hwyl.sexytopo.demo

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * The iOS entry point: a `UIViewController` hosting the shared Compose UI, which the SwiftUI app in `iosApp/` embeds.
 *
 * Drawn on the main thread, not Compose's rendering thread. With the two apart, the app hung on a
 * phone, twice from the same deadlock: the main thread, inside the Objective-C runtime's lock on
 * weak references (answering a compass reading, or a touch), stopped for Kotlin's garbage
 * collector; the rendering thread, freeing a texture, waited on that same lock; and the collector
 * waited for the rendering thread. On one thread, the drawing can't be waiting on the main thread.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun MainViewController(): UIViewController =
    ComposeUIViewController(configure = { parallelRendering = false }) { App() }
