package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.core.UrlResolver
import java.io.ByteArrayInputStream

object WebClientFactory {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"

    @Volatile
    private var defaultMobileUa: String? = null

    fun applyWebSettings(webView: WebView, desktop: Boolean, zoomPercent: Int) {
        webView.settings.apply {
            if (defaultMobileUa == null) defaultMobileUa = userAgentString
            val targetUa = if (desktop) DESKTOP_UA else defaultMobileUa
            if (userAgentString != targetUa) userAgentString = targetUa
            textZoom = zoomPercent.coerceIn(75, 150)
            useWideViewPort = true
            loadWithOverviewMode = true
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        tabId: String,
        isPrivate: Boolean,
        callbacks: WebHostCallbacks
    ): WebView {
        val webView = object : WebView(context) {
            override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
                super.onScrollChanged(l, t, oldl, oldt)
                callbacks.onScroll(tabId, t, oldt)
            }
        }

        webView.setBackgroundColor(if (callbacks.isDarkTheme()) Color.BLACK else Color.WHITE)
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        webView.isHorizontalScrollBarEnabled = false

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(false)
            if (isPrivate) {
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
        }

        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !isPrivate)

        webView.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            if (UrlResolver.isSafeWebUrl(url)) {
                callbacks.onDownload(url, contentDisposition, mimeType)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            private var currentHost: String = ""

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUri = request?.url ?: return null
                if (request.isForMainFrame) return null
                if (!callbacks.isShieldEnabledForHost(currentHost)) return null
                val reqHost = reqUri.host.orEmpty()
                if (ContentShield.shouldBlock(reqHost, currentHost)) {
                    callbacks.onTrackerBlocked()
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        204,
                        "Blocked",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (UrlResolver.isBlockedScheme(url)) return true
                return !UrlResolver.isSafeWebUrl(url)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val safe = url.orEmpty()
                currentHost = UrlResolver.extractHost(safe)
                view?.let {
                    applyWebSettings(
                        it,
                        desktop = callbacks.isDesktopEnabledForHost(currentHost),
                        zoomPercent = callbacks.getZoomForHost(currentHost)
                    )
                }
                callbacks.onPageStarted(tabId, safe)
                callbacks.onNavigationState(tabId, view?.canGoBack() == true, view?.canGoForward() == true)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val safe = url.orEmpty()
                currentHost = UrlResolver.extractHost(safe)
                if (callbacks.isShieldEnabledForHost(currentHost)) {
                    view?.evaluateJavascript(ContentShield.COSMETIC_CLEANUP_JS, null)
                }
                callbacks.onPageFinished(tabId, safe, view?.title.orEmpty(), view?.scrollY ?: 0)
                callbacks.onNavigationState(tabId, view?.canGoBack() == true, view?.canGoForward() == true)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame != true) return
                val code = error?.errorCode ?: 0
                val offline = code == ERROR_HOST_LOOKUP || code == ERROR_CONNECT || code == ERROR_TIMEOUT
                callbacks.onPageError(tabId, offline, error?.description?.toString().orEmpty())
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                handler?.cancel()
                val host = UrlResolver.extractHost(error?.url)
                callbacks.onSslBlocked(host.ifBlank { "this site" })
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                callbacks.onRendererCrashed(tabId)
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgress(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) callbacks.onTitle(tabId, title)
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                request ?: return
                val host = UrlResolver.extractHost(request.origin?.toString())
                val wantsCamera = request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                val wantsMic = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                if (!wantsCamera && !wantsMic) {
                    request.deny()
                    return
                }
                callbacks.onPermissionRequest(host, wantsCamera, wantsMic) { allow ->
                    if (allow) request.grant(request.resources) else request.deny()
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                if (origin == null || callback == null) return
                callbacks.onLocationRequest(UrlResolver.extractHost(origin), origin, callback)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                if (filePathCallback == null) return false
                return callbacks.onShowFileChooser(filePathCallback)
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || callback == null) return
                callbacks.onEnterFullscreen(view) {
                    runCatching { callback.onCustomViewHidden() }
                }
            }

            override fun onHideCustomView() {
                callbacks.onExitFullscreen()
            }
        }

        return webView
    }
}
