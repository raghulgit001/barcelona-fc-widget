package com.barcelonafc.tracker

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = WebViewClient()
        }
        setContentView(webView)

        openTargetPage(intent)
        // Refresh widgets whenever user opens the app
        BarcelonaWidgetProvider.updateAllWidgets(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openTargetPage(intent)
    }

    private fun openTargetPage(intent: Intent?) {
        val deepLinkId = intent?.data?.getQueryParameter("id")
        val extraId = intent?.getStringExtra(BarcelonaWidgetProvider.EXTRA_MATCH_ID)
        val matchId = deepLinkId ?: extraId

        val url = if (!matchId.isNullOrBlank()) {
            "file:///android_asset/barcelona_fc.html?match=${Uri.encode(matchId)}"
        } else {
            "file:///android_asset/barcelona_fc.html"
        }
        webView.loadUrl(url)
    }
}
