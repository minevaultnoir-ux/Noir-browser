package com.example.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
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
    val code: Int,
    val isSslError: Boolean = false,
    val isSafeBrowsing: Boolean = false
)

interface WebViewCallbacks {
    fun onPageStarted(cardId: String, url: String)
    fun onPageFinished(cardId: String, url: String, title: String)
    fun onTitleChanged(cardId: String, title: String)
    fun onProgressChanged(cardId: String, progress: Int)
    fun onHistoryStateChanged(cardId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageError(cardId: String, error: PageErrorInfo)
    fun onErrorCleared(cardId: String)
    fun onPopupBlocked(cardId: String)
    fun onAdBlocked(cardId: String)
    fun onGoogleSignInDetected(cardId: String, url: String)
    fun onExternalAppRequest(cardId: String, scheme: String, rawUri: String, sourceDomain: String)
    fun onRendererCrashed(cardId: String, webView: WebView, didCrash: Boolean)
    fun onDownloadStarted(message: String)
    fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideFullscreen()
    fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ): Boolean
    fun isAdBlockActiveForUrl(pageUrl: String?): Boolean
}

object SafeWebViewFactory {

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        cardId: String,
        savedState: Bundle?,
        fallbackUrl: String,
        callbacks: WebViewCallbacks
    ): WebView {
        val webView = WebView(context).apply {
            setBackgroundColor(Color.parseColor("#0B0D11"))
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        // Security baseline: NO JavaScript interfaces ever added.
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            setGeolocationEnabled(false)
            @Suppress("DEPRECATION")
            saveFormData = false

            // Disable file & content access to prevent local data exfiltration
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false

            // Block mixed HTTP content inside HTTPS pages
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

            // Block unsolicited popups
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)

            // Pinch zoom supported without default zoom buttons
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false

            // Viewport & media
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = false

            // Enable Safe Browsing on API 26+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }

            cacheMode = WebSettings.LOAD_DEFAULT
        }

        // First-party cookies allowed; third-party tracking cookies blocked
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, false)
        }

        // Hardened download listener using system DownloadManager
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val cleanUrl = UrlUtils.stripControlChars(url.orEmpty()).trim()
            if (!UrlUtils.isSafeHttpUrl(cleanUrl)) {
                callbacks.onDownloadStarted("Blocked unsafe download link.")
                return@setDownloadListener
            }
            val parsedUri = runCatching { Uri.parse(cleanUrl) }.getOrNull()
            val isHttpsDownload = parsedUri?.scheme?.equals("https", ignoreCase = true) == true
            if (!isHttpsDownload) {
                callbacks.onDownloadStarted("Blocked insecure HTTP download.")
                return@setDownloadListener
            }

            val guessed = URLUtil.guessFileName(cleanUrl, contentDisposition, mimeType)
            val safeFileName = sanitizeDownloadName(guessed)

            runCatching {
                val request = DownloadManager.Request(parsedUri).apply {
                    setMimeType(mimeType)
                    if (!userAgent.isNullOrBlank()) {
                        addRequestHeader("User-Agent", UrlUtils.stripControlChars(userAgent))
                    }
                    // Only attach cookies on verified HTTPS downloads
                    val cookies = CookieManager.getInstance().getCookie(cleanUrl)
                    if (!cookies.isNullOrBlank()) {
                        addRequestHeader("cookie", UrlUtils.stripControlChars(cookies))
                    }
                    setTitle(safeFileName)
                    setDescription("Downloading via Nocturne")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeFileName)
                    } else {
                        setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, safeFileName)
                    }
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                callbacks.onDownloadStarted("Downloading $safeFileName")
            }.onFailure {
                callbacks.onDownloadStarted("Could not start download.")
            }
        }

        webView.webViewClient = NocturneWebViewClient(cardId, webView, callbacks)
        webView.webChromeClient = NocturneWebChromeClient(cardId, callbacks)

        if (savedState != null) {
            val restored = webView.restoreState(savedState)
            if (restored == null && UrlUtils.isSafeHttpUrl(fallbackUrl)) {
                webView.loadUrl(fallbackUrl)
            }
        } else if (UrlUtils.isSafeHttpUrl(fallbackUrl)) {
            webView.loadUrl(fallbackUrl)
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

private class NocturneWebViewClient(
    private val cardId: String,
    private val webView: WebView,
    private val callbacks: WebViewCallbacks
) : WebViewClient() {

    @Volatile
    private var currentMainHost: String? = null

    @Volatile
    private var currentMainUrl: String? = null

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url ?: return true
        val raw = UrlUtils.stripControlChars(uri.toString()).trim()
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()

        // Strictly block internal/executable schemes even when obfuscated
        if (UrlUtils.isBlockedInternalScheme(raw)) {
            return true
        }

        if (scheme == "http" || scheme == "https") {
            if (!UrlUtils.isSafeHttpUrl(raw)) return true
            if (request.isForMainFrame && UrlUtils.isGoogleSignInUrl(raw)) {
                callbacks.onGoogleSignInDetected(cardId, raw)
            }
            return false
        }

        // Only top-level user-initiated transitions may ask to open external apps
        if (!request.isForMainFrame) {
            return true
        }

        val sourceDomain = UrlUtils.displayDomain(currentMainUrl ?: view.url)
        callbacks.onExternalAppRequest(cardId, scheme.ifBlank { "app" }, raw, sourceDomain)
        return true
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        if (request.isForMainFrame) return null
        val pageUrl = currentMainUrl
        if (!callbacks.isAdBlockActiveForUrl(pageUrl)) return null

        val reqUrl = request.url?.toString() ?: return null
        if (AdBlocker.isBlocked(reqUrl, currentMainHost)) {
            callbacks.onAdBlocked(cardId)
            return WebResourceResponse(
                "text/plain",
                "utf-8",
                ByteArrayInputStream(ByteArray(0))
            )
        }
        return null
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank()) {
            currentMainUrl = url
            currentMainHost = UrlUtils.extractHost(url)
            callbacks.onErrorCleared(cardId)
            callbacks.onPageStarted(cardId, url)
            if (UrlUtils.isGoogleSignInUrl(url)) {
                callbacks.onGoogleSignInDetected(cardId, url)
            }
        }
        callbacks.onHistoryStateChanged(cardId, view.canGoBack(), view.canGoForward())
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        val finalUrl = url ?: view.url.orEmpty()
        if (finalUrl.isNotBlank()) {
            currentMainUrl = finalUrl
            currentMainHost = UrlUtils.extractHost(finalUrl)
            callbacks.onPageFinished(cardId, finalUrl, view.title.orEmpty())
        }
        callbacks.onHistoryStateChanged(cardId, view.canGoBack(), view.canGoForward())
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        if (request.isForMainFrame) {
            val failingUrl = request.url?.toString().orEmpty()
            callbacks.onPageError(
                cardId,
                PageErrorInfo(
                    url = failingUrl,
                    message = error.description?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Could not reach this site.",
                    code = error.errorCode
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
        // Cancel silent HTTP auth challenges by default
        handler?.cancel()
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?
    ) {
        // STRICT SECURITY RULE: Never ignore SSL errors. Always cancel.
        handler?.cancel()
        val failingUrl = error?.url ?: view?.url.orEmpty()
        callbacks.onPageError(
            cardId,
            PageErrorInfo(
                url = failingUrl,
                message = "The security certificate for this site is not trusted. Connection blocked for your safety.",
                code = error?.primaryError ?: -1,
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
        val failingUrl = request?.url?.toString() ?: view?.url.orEmpty()
        callbacks.onPageError(
            cardId,
            PageErrorInfo(
                url = failingUrl,
                message = "Safe Browsing flagged this page as potentially harmful and stepped back to safety.",
                code = threatType,
                isSafeBrowsing = true
            )
        )
    }

    override fun onRenderProcessGone(
        view: WebView?,
        detail: RenderProcessGoneDetail?
    ): Boolean {
        val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            detail?.didCrash() ?: true
        } else {
            true
        }
        callbacks.onRendererCrashed(cardId, view ?: webView, didCrash)
        return true
    }
}

private class NocturneWebChromeClient(
    private val cardId: String,
    private val callbacks: WebViewCallbacks
) : WebChromeClient() {

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        if (!title.isNullOrBlank()) {
            callbacks.onTitleChanged(cardId, title)
        }
    }

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        callbacks.onProgressChanged(cardId, newProgress)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        // Deny hardware/sensor/DRM permission requests by default for privacy
        request?.deny()
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        // Deny location requests silently
        callback?.invoke(origin, false, false)
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?
    ): Boolean {
        if (!isUserGesture || view == null) {
            callbacks.onPopupBlocked(cardId)
            return false
        }
        val extra = view.hitTestResult.extra
        if (!extra.isNullOrBlank() && UrlUtils.isSafeHttpUrl(extra) &&
            !AdBlocker.isBlockedHost(UrlUtils.extractHost(extra))
        ) {
            view.loadUrl(extra)
        } else {
            callbacks.onPopupBlocked(cardId)
        }
        return false
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view != null && callback != null) {
            callbacks.onShowFullscreen(view, callback)
        }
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
