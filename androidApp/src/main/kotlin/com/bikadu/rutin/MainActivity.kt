package com.bikadu.rutin

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.webkit.*
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri

class MainActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var lastBackTime = 0L
    private val exitDelay = 2000L
    private val siteHost = ""
    private var afterLogin = false

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val selectedUris = if (result.resultCode == RESULT_OK) {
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
            filePathCallback?.onReceiveValue(selectedUris)
            filePathCallback = null
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    detectLoginState()
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView,
                    filePathCallback: ValueCallback<Array<Uri>>,
                    fileChooserParams: FileChooserParams
                ): Boolean {
                    this@MainActivity.filePathCallback = filePathCallback
                    val intent = fileChooserParams.createIntent()
                    val chooser = Intent.createChooser(intent, "Pilih file")
                    fileChooserLauncher.launch(chooser)
                    return true
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                runCatching {
                    val request = DownloadManager.Request(url.toUri())
                        .setMimeType(mimetype)
                        .addRequestHeader("User-Agent", userAgent)
                        .setTitle(URLUtil.guessFileName(url, contentDisposition, mimetype))
                        .setDescription("Mengunduh file...")
                        .setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )
                        .setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS,
                            URLUtil.guessFileName(url, contentDisposition, mimetype)
                        )
                    val downloadManager =
                        getSystemService(DOWNLOAD_SERVICE) as DownloadManager
                    downloadManager.enqueue(request)
                    Toast.makeText(this@MainActivity, "Unduhan dimulai", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(
                        this@MainActivity,
                        "Gagal mengunduh file",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            loadUrl(siteHost)
        }

        setContentView(webView)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val now = System.currentTimeMillis()
                if (now - lastBackTime <= exitDelay) {
                    finish()
                } else {
                    lastBackTime = now
                    Toast.makeText(
                        this@MainActivity,
                        "Tekan kembali lagi untuk keluar",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })
    }

    private fun detectLoginState() {
        webView.evaluateJavascript(
            "(function(){var p=document.querySelector('input[type=password]');return p?true:false;})()"
        ) { result ->
            val isOnLoginPage = result?.trim('"') == "true"
            val wasNotLoggedIn = !afterLogin

            afterLogin = !isOnLoginPage

            if (afterLogin && wasNotLoggedIn) {
                webView.clearHistory()
            }

            val url = webView.url.orEmpty()
            Log.d("WebViewAuth", "URL: $url | hasPasswordField: ${result?.trim('"')} | afterLogin: $afterLogin")
        }
    }
}