package com.bikadu.rutin

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Composable WebView lintas platform.
 *
 * Menangani seluruh logika WebView internal per platform (upload, download,
 * deteksi login, dan navigasi back). Saat user menekan back ganda di state
 * terakhir untuk keluar, [onExitRequest] dipanggil sehingga App dapat menutup
 * window/activity-nya sendiri.
 */
@Composable
expect fun BrowserView(
    url: String = BROWSER_HOST,
    onExitRequest: () -> Unit = {},
    modifier: Modifier = Modifier,
)
