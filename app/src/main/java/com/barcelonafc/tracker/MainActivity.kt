package com.barcelonafc.tracker

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B1120"))
        }

        try {
            val wv = WebView(this).apply {
                setBackgroundColor(Color.parseColor("#0B1120"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        Log.w("BarcelonaFC", "WebView resource error: ${error?.description}")
                    }
                }
            }
            webView = wv
            root.addView(
                wv,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            setContentView(root)
            openTargetPage(intent)

            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val current = webView
                    if (current != null && current.canGoBack()) {
                        current.goBack()
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            })
        } catch (e: Throwable) {
            Log.e("BarcelonaFC", "WebView initialization failed", e)
            val fallback = TextView(this).apply {
                setTextColor(Color.WHITE)
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(48, 48, 48, 48)
                text = "Barcelona FC\n\nUnable to start WebView:\n${e.localizedMessage ?: e.javaClass.simpleName}\n\nPlease update Android System WebView from Google Play."
            }
            root.addView(fallback)
            setContentView(root)
        }

        // Safely refresh widgets without ever crashing the app
        try {
            BarcelonaWidgetProvider.updateAllWidgets(this)
        } catch (e: Throwable) {
            Log.e("BarcelonaFC", "Widget refresh on launch failed", e)
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            BarcelonaWidgetProvider.updateAllWidgets(this)
        } catch (e: Throwable) {
            Log.w("BarcelonaFC", "Widget refresh on resume skipped", e)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openTargetPage(intent)
    }

    private fun openTargetPage(intent: Intent?) {
        val wv = webView ?: return
        val deepLinkId = intent?.data?.getQueryParameter("id")
        val extraId = intent?.getStringExtra(BarcelonaWidgetProvider.EXTRA_MATCH_ID)
        val matchId = deepLinkId ?: extraId

        val url = if (!matchId.isNullOrBlank()) {
            "file:///android_asset/barcelona_fc.html?match=${Uri.encode(matchId)}"
        } else {
            "file:///android_asset/barcelona_fc.html"
        }
        wv.loadUrl(url)
    }
}
