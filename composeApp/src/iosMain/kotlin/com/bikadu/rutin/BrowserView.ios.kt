package com.bikadu.rutin

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView

@Composable
actual fun BrowserView(
    url: String,
    onExitRequest: () -> Unit,
    modifier: Modifier,
) {
    val webView = WKWebView().apply {
        loadRequest(NSURLRequest(NSURL(string = url)))
    }

    UIKitView(
        factory = { webView },
        modifier = modifier,
        update = {},
        onRelease = {},
        properties = UIKitInteropProperties(
            interactionMode = UIKitInteropInteractionMode.NonCooperative,
            isNativeAccessibilityEnabled = true,
        ),
    )
}