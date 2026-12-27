package com.example.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Environment
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.HttpAuthHandler
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.AdBlocker
import com.example.data.UrlUtils
import java.io.ByteArrayInputStream
import java.util.Locale

data class PageErrorInfo(
    val url: String,
    val message: String,
    val isSslError: Boolean = false,
    val isSafeBrowsing: Boolean = false
)

interface WebViewCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String)
    fun onTitleChanged(tabId: String, title: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageError(tabId: String, error: PageErrorInfo)
    fun onErrorCleared(tabId: String)
    fun onScrollChanged(tabId: String, scrollY: Int, oldScrollY: Int)
    fun onPopupBlocked(tabId: String)
    fun onExternalAppRequest(tabId: String, scheme: String, rawUri: String, sourceDomain: String)
    fun onRendererCrashed(tabId: String, webView: WebView)
    fun onDownloadStarted(fileName: String, url: String)
    fun onDownloadBlockedHttp()
    fun onDownloadFailed()
    fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideFullscreen()
    fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ): Boolean
    fun isAdBlockEnabled(): Boolean
    fun isDesktopSite(): Boolean
    fun isDataSaver(): Boolean
    fun isNightMode(): Boolean
}

object SafeWebViewFactory {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private var defaultMobileUa: String? = null

    fun applySettings(
        webView: WebView,
        desktopSite: Boolean,
        dataSaver: Boolean
    ) {
        webView.settings.apply {
            if (defaultMobileUa == null) {
                defaultMobileUa = userAgentString
            }
            userAgentString = if (desktopSite) DESKTOP_UA else defaultMobileUa
            useWideViewPort = true
            loadWithOverviewMode = desktopSite || true
            textZoom = if (desktopSite) 90 else 105
            loadsImagesAutomatically = !dataSaver
            blockNetworkImage = dataSaver
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        tabId: String,
        initialUrl: String,
        isPrivate: Boolean,
        callbacks: WebViewCallbacks
    ): WebView {
        val webView = object : WebView(context) {
            override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
                super.onScrollChanged(l, t, oldl, oldt)
                callbacks.onScrollChanged(tabId, t, oldt)
            }
        }.apply {
            setBackgroundColor(if (callbacks.isNightMode()) Color.parseColor("#14171A") else Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        // Security baseline: NO JavaScript interfaces ever added.
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = !isPrivate
            databaseEnabled = false
            setGeolocationEnabled(false)
            @Suppress("DEPRECATION")
            saveFormData = false

            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false

            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)

            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false

            mediaPlaybackRequiresUserGesture = false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }

            cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        }

        applySettings(
            webView = webView,
            desktopSite = callbacks.isDesktopSite(),
            dataSaver = callbacks.isDataSaver()
        )

        CookieManager.getInstance().apply {
            setAcceptCookie(!isPrivate)
            setAcceptThirdPartyCookies(webView, false)
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val cleanUrl = UrlUtils.stripControlChars(url.orEmpty()).trim()
            if (!UrlUtils.isSafeHttpUrl(cleanUrl)) {
                callbacks.onDownloadFailed()
                return@setDownloadListener
            }
            val parsedUri = runCatching { Uri.parse(cleanUrl) }.getOrNull()
            if (parsedUri?.scheme?.equals("https", ignoreCase = true) != true) {
                callbacks.onDownloadBlockedHttp()
                return@setDownloadListener
            }
            val safeFileName = sanitizeDownloadName(
                URLUtil.guessFileName(cleanUrl, contentDisposition, mimeType)
            )
            runCatching {
                val request = DownloadManager.Request(parsedUri).apply {
                    setMimeType(mimeType)
                    if (!userAgent.isNullOrBlank()) {
                        addRequestHeader("User-Agent", UrlUtils.stripControlChars(userAgent))
                    }
                    if (!isPrivate) {
                        val cookies = CookieManager.getInstance().getCookie(cleanUrl)
                        if (!cookies.isNullOrBlank()) {
                            addRequestHeader("cookie", UrlUtils.stripControlChars(cookies))
                        }
                    }
                    setTitle(safeFileName)
                    setDescription("Noir Browser")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeFileName)
                    } else {
                        setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, safeFileName)
                    }
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                callbacks.onDownloadStarted(safeFileName, cleanUrl)
            }.onFailure {
                callbacks.onDownloadFailed()
            }
        }

        webView.webViewClient = PothWebViewClient(tabId, webView, callbacks)
        webView.webChromeClient = PothWebChromeClient(tabId, callbacks)

        if (UrlUtils.isSafeHttpUrl(initialUrl)) {
            webView.loadUrl(initialUrl)
        }

        return webView
    }

    private fun sanitizeDownloadName(raw: String): String {
        val cleaned = UrlUtils.stripControlChars(raw)
            .replace("..", "_")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trimStart('.', '_', '-')
            .take(80)
        return cleaned.ifBlank { "download" }
    }
}

private class PothWebViewClient(
    private val tabId: String,
    private val webView: WebView,
    private val callbacks: WebViewCallbacks
) : WebViewClient() {

    @Volatile private var currentMainHost: String? = null
    @Volatile private var currentMainUrl: String? = null

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url ?: return true
        val raw = UrlUtils.stripControlChars(uri.toString()).trim()
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()

        if (UrlUtils.isBlockedInternalScheme(raw)) return true
        if (scheme == "http" || scheme == "https") {
            return !UrlUtils.isSafeHttpUrl(raw)
        }
        if (!request.isForMainFrame) return true

        val sourceDomain = UrlUtils.displayDomain(currentMainUrl ?: view.url)
        callbacks.onExternalAppRequest(tabId, scheme.ifBlank { "app" }, raw, sourceDomain)
        return true
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        if (request.isForMainFrame || !callbacks.isAdBlockEnabled()) return null
        val reqUrl = request.url?.toString() ?: return null
        if (AdBlocker.isBlocked(reqUrl, currentMainHost)) {
            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
        }
        return null
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank()) {
            currentMainUrl = url
            currentMainHost = UrlUtils.extractHost(url)
            callbacks.onErrorCleared(tabId)
            callbacks.onPageStarted(tabId, url)
        }
        callbacks.onHistoryStateChanged(tabId, view.canGoBack(), view.canGoForward())
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        val finalUrl = url ?: view.url.orEmpty()
        if (finalUrl.isNotBlank()) {
            currentMainUrl = finalUrl
            currentMainHost = UrlUtils.extractHost(finalUrl)
            callbacks.onPageFinished(tabId, finalUrl, view.title.orEmpty())
        }
        callbacks.onHistoryStateChanged(tabId, view.canGoBack(), view.canGoForward())
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        if (request.isForMainFrame) {
            callbacks.onPageError(
                tabId,
                PageErrorInfo(
                    url = request.url?.toString().orEmpty(),
                    message = error.description?.toString().orEmpty()
                )
            )
        }
    }

    override fun onReceivedHttpAuthRequest(
        view: WebView?,
        handler: HttpAuthHandler?,
        host: String?,
        realm: String?
    ) {
        handler?.cancel()
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?
    ) {
        handler?.cancel()
        callbacks.onPageError(
            tabId,
            PageErrorInfo(
                url = error?.url ?: view?.url.orEmpty(),
                message = "SSL error",
                isSslError = true
            )
        )
    }

    override fun onSafeBrowsingHit(
        view: WebView?,
        request: WebResourceRequest?,
        threatType: Int,
        callback: SafeBrowsingResponse?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            callback?.backToSafety(true)
        }
        callbacks.onPageError(
            tabId,
            PageErrorInfo(
                url = request?.url?.toString() ?: view?.url.orEmpty(),
                message = "Safe Browsing warning",
                isSafeBrowsing = true
            )
        )
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        callbacks.onRendererCrashed(tabId, view ?: webView)
        return true
    }
}

private class PothWebChromeClient(
    private val tabId: String,
    private val callbacks: WebViewCallbacks
) : WebChromeClient() {

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        if (!title.isNullOrBlank()) callbacks.onTitleChanged(tabId, title)
    }

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        callbacks.onProgressChanged(tabId, newProgress)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        request?.deny()
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        callback?.invoke(origin, false, false)
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?
    ): Boolean {
        if (!isUserGesture || view == null) {
            callbacks.onPopupBlocked(tabId)
            return false
        }
        val extra = view.hitTestResult.extra
        if (!extra.isNullOrBlank() && UrlUtils.isSafeHttpUrl(extra) &&
            !AdBlocker.isBlockedHost(UrlUtils.extractHost(extra))
        ) {
            view.loadUrl(extra)
        } else {
            callbacks.onPopupBlocked(tabId)
        }
        return false
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view != null && callback != null) callbacks.onShowFullscreen(view, callback)
    }

    override fun onHideCustomView() {
        callbacks.onHideFullscreen()
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        if (filePathCallback == null || fileChooserParams == null) return false
        return callbacks.onShowFileChooser(filePathCallback, fileChooserParams)
    }
}
