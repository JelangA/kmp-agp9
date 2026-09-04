package com.bikadu.rutin

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun App(onExitRequest: () -> Unit = {}) {
    MaterialTheme {
        BrowserView(
            url = BROWSER_HOST,
            onExitRequest = onExitRequest,
            modifier = Modifier.fillMaxSize(),
        )
    }
}