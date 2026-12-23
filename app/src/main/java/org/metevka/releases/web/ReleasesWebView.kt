package org.metevka.releases.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject

/**
 * WebView, который загружает локальную Material 3 страницу из assets/www
 * через WebViewAssetLoader (https://appassets.androidplatform.net/...).
 *
 * Наружу (в браузер) уходят только обычные http(s)-ссылки из описаний релизов.
 * Скачивание файлов обрабатывается нативно, поэтому произвольные сайты
 * не открываются внутри оболочки.
 */
class ReleasesWebView(
    context: Context,
    bridge: WebBridge,
    private val onDirectDownload: (url: String, fileName: String) -> Unit,
) {
    val view: WebView = WebView(context)

    private val assetLoader = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .build()

    private var pageReady = false
    private var destroyed = false
    private var lastState: String? = null

    init {
        configure()
        view.addJavascriptInterface(bridge, BRIDGE_NAME)
        view.webChromeClient = WebChromeClient()
        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val url = request?.url ?: return null
                if (url.host == ASSET_HOST) return assetLoader.shouldInterceptRequest(url)
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url ?: return true
                if (isAppUrl(url.toString())) return false
                val scheme = url.scheme?.lowercase()
                if (scheme == "http" || scheme == "https") openExternal(url.toString())
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (url != null && isAppUrl(url)) pageReady = false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (url != null && isAppUrl(url)) {
                    pageReady = true
                    lastState?.let(::evaluateState)
                }
            }
        }
        view.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            if (url.startsWith("http://") || url.startsWith("https://")) {
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                onDirectDownload(url, fileName)
            }
        }
        view.loadUrl(START_URL)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure() {
        val settings = view.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.mediaPlaybackRequiresUserGesture = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.safeBrowsingEnabled = true

        view.overScrollMode = View.OVER_SCROLL_NEVER
        view.isVerticalScrollBarEnabled = false
        view.isHorizontalScrollBarEnabled = false
        view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
    }

    fun setBackgroundColor(color: Int) {
        if (!destroyed) view.setBackgroundColor(color)
    }

    /** Передаёт странице актуальную палитру и данные. Если страница ещё грузится, состояние запомнится. */
    fun pushState(json: String) {
        lastState = json
        if (pageReady) evaluateState(json)
    }

    private fun evaluateState(json: String) {
        if (destroyed) return
        view.evaluateJavascript(
            "window.ReleasesUI && window.ReleasesUI.applyState(${JSONObject.quote(json)});",
            null,
        )
    }

    private fun isAppUrl(url: String): Boolean = url.startsWith(APP_BASE)

    private fun openExternal(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            view.context.startActivity(intent)
        }.onFailure { error ->
            if (error !is ActivityNotFoundException) {
                // Некорректная ссылка из описания релиза — просто игнорируем.
            }
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        pageReady = false
        view.removeJavascriptInterface(BRIDGE_NAME)
        view.stopLoading()
        view.webViewClient = WebViewClient()
        view.webChromeClient = null
        view.setDownloadListener(null)
        (view.parent as? ViewGroup)?.removeView(view)
        view.destroy()
    }

    private companion object {
        const val ASSET_HOST = "appassets.androidplatform.net"
        const val APP_BASE = "https://$ASSET_HOST/assets/www/"
        const val START_URL = "${APP_BASE}index.html"
        const val BRIDGE_NAME = "AndroidReleases"
    }
}
