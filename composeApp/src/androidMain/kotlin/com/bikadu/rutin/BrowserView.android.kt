package com.bikadu.rutin

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import android.webkit.*
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri

private class FileChooserHolder {
    var callback: ValueCallback<Array<Uri>>? = null
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun BrowserView(
    url: String,
    onExitRequest: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val fileChooserHolder = remember { FileChooserHolder() }
    var lastBackTime = 0L
    var afterLogin = false

    val fileChooserLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val selectedUris = if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data
                if (data != null) {
                    if (data.clipData != null) {
                        Array(data.clipData!!.itemCount) { i ->
                            data.clipData!!.getItemAt(i).uri
                        }
                    } else if (data.data != null) {
                        arrayOf(data.data!!)
                    } else {
                        null
                    }
                } else {
                    null
                }
            } else {
                null
            }
            fileChooserHolder.callback?.onReceiveValue(selectedUris)
            fileChooserHolder.callback = null
        }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    evaluateJavascript(
                        "(function(){var p=document.querySelector('input[type=password]');return p?true:false;})()"
                    ) { result ->
                        val isOnLoginPage = result?.trim('"') == "true"
                        val wasNotLoggedIn = !afterLogin
                        afterLogin = !isOnLoginPage
                        if (afterLogin && wasNotLoggedIn) {
                            clearHistory()
                        }
                        Log.d("WebViewAuth", "URL: $url | afterLogin: $afterLogin")
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView,
                    filePathCallback: ValueCallback<Array<Uri>>,
                    fileChooserParams: FileChooserParams
                ): Boolean {
                    fileChooserHolder.callback = filePathCallback
                    val intent = fileChooserParams.createIntent()
                    val chooser = Intent.createChooser(intent, "Pilih file")
                    fileChooserLauncher.launch(chooser)
                    return true
                }
            }

            setDownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, _ ->
                runCatching {
                    val request = DownloadManager.Request(downloadUrl.toUri())
                        .setMimeType(mimetype)
                        .addRequestHeader("User-Agent", userAgent)
                        .setTitle(URLUtil.guessFileName(downloadUrl, contentDisposition, mimetype))
                        .setDescription("Mengunduh file...")
                        .setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )
                        .setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS,
                            URLUtil.guessFileName(downloadUrl, contentDisposition, mimetype)
                        )
                    val downloadManager =
                        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    downloadManager.enqueue(request)
                    Toast.makeText(context, "Unduhan dimulai", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Gagal mengunduh file", Toast.LENGTH_SHORT).show()
                }
            }

            loadUrl(url)
        }
    }

    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    DisposableEffect(backDispatcher) {
        val callback = backDispatcher?.let { dispatcher ->
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastBackTime <= EXIT_DELAY_MS) {
                            onExitRequest()
                        } else {
                            lastBackTime = now
                            Toast.makeText(
                                context,
                                "Tekan kembali lagi untuk keluar",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }.also { dispatcher.addCallback(it) }
        }
        onDispose { callback?.remove() }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}