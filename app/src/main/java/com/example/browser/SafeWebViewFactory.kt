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
import android.webkit.MimeTypeMap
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
import com.example.data.NetworkUtils
import com.example.data.UrlUtils
import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class PageErrorKind {
    GENERAL,
    NO_INTERNET,
    TIMEOUT,
    HOST_NOT_FOUND,
    SSL,
    SAFE_BROWSING
}

data class PageErrorInfo(
    val url: String,
    val message: String,
    val isSslError: Boolean = false,
    val isSafeBrowsing: Boolean = false,
    val kind: PageErrorKind = PageErrorKind.GENERAL
)

interface WebViewCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String, saveHistory: Boolean)
    fun onUrlUpdated(tabId: String, url: String)
    fun onTitleChanged(tabId: String, title: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageError(tabId: String, error: PageErrorInfo)
    fun onErrorCleared(tabId: String)
    fun onScrollChanged(tabId: String, scrollY: Int, oldScrollY: Int)
    fun onPopupBlocked(tabId: String)
    fun onExternalAppRequest(tabId: String, scheme: String, rawUri: String, sourceDomain: String)
    fun onRendererCrashed(tabId: String, webView: WebView)
    fun onDownloadStarted(fileName: String, url: String, downloadId: Long, mimeType: String)
    fun onDownloadDuplicate()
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
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

    private const val DUPLICATE_DOWNLOAD_WINDOW_MS = 3_000L

    private var defaultMobileUa: String? = null
    private val recentDownloads = ConcurrentHashMap<String, Long>()

    // 1x1 transparent poster prevents black/grey square flicker before HTML5 video frames decode
    private val transparentPoster: Bitmap by lazy {
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }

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
            loadWithOverviewMode = true
            textZoom = if (desktopSite) 90 else 100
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
            // Explicitly use hardware layer for smooth scrolling and YouTube HTML5 video playback
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
        }

        // Security baseline: NO JavaScript interfaces ever added.
        webView.settings.apply {
            javaScriptEnabled = true
            // Keep DOM storage ON so YouTube, News, and modern web apps never render blank screens.
            // Private sessions clear WebStorage, cookies, and cache when closed.
            domStorageEnabled = true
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

            // Needed for reliable YouTube and HTML5 video transitions and autoplay after tap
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
            handleDownload(
                context = context,
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                isPrivate = isPrivate,
                callbacks = callbacks
            )
        }

        webView.webViewClient = PothWebViewClient(context, tabId, webView, callbacks)
        webView.webChromeClient = PothWebChromeClient(context, tabId, callbacks)

        if (UrlUtils.isSafeHttpUrl(initialUrl)) {
            webView.loadUrl(initialUrl)
        }

        return webView
    }

    private fun handleDownload(
        context: Context,
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        isPrivate: Boolean,
        callbacks: WebViewCallbacks
    ) {
        val cleanUrl = UrlUtils.stripControlChars(url.orEmpty()).trim()
        if (!UrlUtils.isSafeHttpUrl(cleanUrl)) {
            callbacks.onDownloadFailed()
            return
        }
        val parsedUri = runCatching { Uri.parse(cleanUrl) }.getOrNull()
        if (parsedUri?.scheme?.equals("https", ignoreCase = true) != true) {
            callbacks.onDownloadBlockedHttp()
            return
        }

        // Deduplicate rapid accidental double-taps on the same download link
        val now = System.currentTimeMillis()
        val last = recentDownloads[cleanUrl]
        if (last != null && now - last < DUPLICATE_DOWNLOAD_WINDOW_MS) {
            callbacks.onDownloadDuplicate()
            return
        }
        recentDownloads[cleanUrl] = now
        if (recentDownloads.size > 60) {
            recentDownloads.entries.removeIf { now - it.value > 60_000L }
        }

        val guessed = URLUtil.guessFileName(cleanUrl, contentDisposition, mimeType)
        val safeFileName = sanitizeDownloadName(guessed)
        val resolvedMime = resolveMimeType(safeFileName, mimeType)

        runCatching {
            val request = DownloadManager.Request(parsedUri).apply {
                if (resolvedMime.isNotBlank()) {
                    setMimeType(resolvedMime)
                }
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
            val downloadId = dm.enqueue(request)
            callbacks.onDownloadStarted(safeFileName, cleanUrl, downloadId, resolvedMime)
        }.onFailure {
            recentDownloads.remove(cleanUrl)
            callbacks.onDownloadFailed()
        }
    }

    private fun resolveMimeType(fileName: String, serverMime: String?): String {
        val cleanMime = serverMime?.substringBefore(';')?.trim().orEmpty()
        if (cleanMime.isNotEmpty() && !cleanMime.equals("application/octet-stream", ignoreCase = true)) {
            return cleanMime
        }
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isNotEmpty()) {
            val mapped = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            if (!mapped.isNullOrBlank()) return mapped
        }
        return cleanMime
    }

    /**
     * Sanitizes filename while preserving its file extension (e.g., .pdf, .jpg, .zip).
     */
    internal fun sanitizeDownloadName(raw: String): String {
        val cleaned = UrlUtils.stripControlChars(raw)
            .replace("..", "_")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trimStart('.', '_', '-')

        if (cleaned.isBlank()) return "download"

        val dotIndex = cleaned.lastIndexOf('.')
        return if (dotIndex in 1 until cleaned.lastIndex && cleaned.length - dotIndex <= 10) {
            val stem = cleaned.substring(0, dotIndex).take(64).ifBlank { "download" }
            val ext = cleaned.substring(dotIndex + 1).lowercase(Locale.US)
            "$stem.$ext"
        } else {
            cleaned.take(72)
        }
    }

    internal fun defaultVideoPosterBitmap(): Bitmap = transparentPoster
}

private class PothWebViewClient(
    private val context: Context,
    private val tabId: String,
    private val webView: WebView,
    private val callbacks: WebViewCallbacks
) : WebViewClient() {

    @Volatile private var currentMainHost: String? = null
    @Volatile private var currentMainUrl: String? = null
    @Volatile private var mainFrameFailedUrl: String? = null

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
            val path = request.url?.path?.lowercase(Locale.US).orEmpty()
            val mime = when {
                path.endsWith(".js") -> "text/javascript"
                path.endsWith(".css") -> "text/css"
                path.endsWith(".json") -> "application/json"
                else -> "text/plain"
            }
            return WebResourceResponse(mime, "utf-8", ByteArrayInputStream(ByteArray(0)))
        }
        return null
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank() && !url.equals("about:blank", ignoreCase = true)) {
            mainFrameFailedUrl = null
            currentMainUrl = url
            currentMainHost = UrlUtils.extractHost(url)
            callbacks.onErrorCleared(tabId)
            callbacks.onPageStarted(tabId, url)
        }
        callbacks.onHistoryStateChanged(tabId, view.canGoBack(), view.canGoForward())
    }

    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
        super.doUpdateVisitedHistory(view, url, isReload)
        if (view == null || url.isNullOrBlank() || url.equals("about:blank", ignoreCase = true)) return
        // Keeps YouTube / SPA address bar and Back/Forward states synced during pushState navigation
        if (UrlUtils.isSafeHttpUrl(url)) {
            currentMainUrl = url
            currentMainHost = UrlUtils.extractHost(url)
            callbacks.onUrlUpdated(tabId, url)
        }
        callbacks.onHistoryStateChanged(tabId, view.canGoBack(), view.canGoForward())
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        val finalUrl = url ?: view.url.orEmpty()
        if (finalUrl.isNotBlank() && !finalUrl.equals("about:blank", ignoreCase = true)) {
            currentMainUrl = finalUrl
            currentMainHost = UrlUtils.extractHost(finalUrl)
            val failed = mainFrameFailedUrl != null && mainFrameFailedUrl == finalUrl
            callbacks.onPageFinished(
                tabId = tabId,
                url = finalUrl,
                title = view.title.orEmpty(),
                saveHistory = !failed && UrlUtils.isSafeHttpUrl(finalUrl)
            )
        }
        callbacks.onHistoryStateChanged(tabId, view.canGoBack(), view.canGoForward())
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        if (!request.isForMainFrame) return
        val desc = error.description?.toString().orEmpty()
        // Ignore harmless aborted requests caused by user tapping Stop or quick JS redirects
        if (desc.contains("ERR_ABORTED", ignoreCase = true)) return

        val failedUrl = request.url?.toString().orEmpty()
        mainFrameFailedUrl = failedUrl

        val kind = when {
            !NetworkUtils.isConnected(context) -> PageErrorKind.NO_INTERNET
            error.errorCode == ERROR_HOST_LOOKUP -> PageErrorKind.HOST_NOT_FOUND
            error.errorCode == ERROR_TIMEOUT -> PageErrorKind.TIMEOUT
            error.errorCode == ERROR_CONNECT -> PageErrorKind.NO_INTERNET
            else -> PageErrorKind.GENERAL
        }

        callbacks.onPageError(
            tabId,
            PageErrorInfo(
                url = failedUrl,
                message = desc,
                kind = kind
            )
        )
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
        val failedUrl = error?.url ?: view?.url.orEmpty()
        mainFrameFailedUrl = failedUrl
        callbacks.onPageError(
            tabId,
            PageErrorInfo(
                url = failedUrl,
                message = "SSL error",
                isSslError = true,
                kind = PageErrorKind.SSL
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
        val failedUrl = request?.url?.toString() ?: view?.url.orEmpty()
        mainFrameFailedUrl = failedUrl
        callbacks.onPageError(
            tabId,
            PageErrorInfo(
                url = failedUrl,
                message = "Safe Browsing warning",
                isSafeBrowsing = true,
                kind = PageErrorKind.SAFE_BROWSING
            )
        )
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        callbacks.onRendererCrashed(tabId, view ?: webView)
        return true
    }
}

private class PothWebChromeClient(
    private val context: Context,
    private val tabId: String,
    private val callbacks: WebViewCallbacks
) : WebChromeClient() {

    override fun getDefaultVideoPoster(): Bitmap = SafeWebViewFactory.defaultVideoPosterBitmap()

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        if (!title.isNullOrBlank()) callbacks.onTitleChanged(tabId, title)
    }

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        callbacks.onProgressChanged(tabId, newProgress)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        // Security: never auto-grant camera, microphone, or DRM permissions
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

        val hitExtra = view.hitTestResult.extra
        if (!hitExtra.isNullOrBlank() && UrlUtils.isSafeHttpUrl(hitExtra)) {
            if (!AdBlocker.isBlockedHost(UrlUtils.extractHost(hitExtra))) {
                view.loadUrl(hitExtra)
            } else {
                callbacks.onPopupBlocked(tabId)
            }
            return false
        }

        // Handle JS window.open() / target="_blank" safely via WebViewTransport
        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: run {
            callbacks.onPopupBlocked(tabId)
            return false
        }

        return runCatching {
            val interceptor = WebView(context)
            var destroyed = false
            val destroyOnce = {
                if (!destroyed) {
                    destroyed = true
                    interceptor.post { runCatching { interceptor.destroy() } }
                }
            }
            interceptor.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    wv: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val target = UrlUtils.stripControlChars(request.url?.toString().orEmpty()).trim()
                    if (UrlUtils.isSafeHttpUrl(target) &&
                        !AdBlocker.isBlockedHost(UrlUtils.extractHost(target))
                    ) {
                        view.post { view.loadUrl(target) }
                    } else if (!UrlUtils.isBlockedInternalScheme(target)) {
                        val sourceDomain = UrlUtils.displayDomain(view.url)
                        callbacks.onExternalAppRequest(
                            tabId,
                            request.url?.scheme?.lowercase(Locale.US).orEmpty().ifBlank { "app" },
                            target,
                            sourceDomain
                        )
                    } else {
                        callbacks.onPopupBlocked(tabId)
                    }
                    destroyOnce()
                    return true
                }
            }
            transport.webView = interceptor
            resultMsg.sendToTarget()
            // Safety cleanup in case target never triggers navigation
            interceptor.postDelayed(destroyOnce, 5_000L)
            true
        }.getOrElse {
            callbacks.onPopupBlocked(tabId)
            false
        }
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
