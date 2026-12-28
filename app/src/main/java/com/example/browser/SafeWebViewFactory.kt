package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.HttpAuthHandler
import android.webkit.JavascriptInterface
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
    fun onSafeBrowsingPrompt(tabId: String, url: String, threatType: Int, response: SafeBrowsingResponse?)
    fun onPermissionPrompt(tabId: String, originHost: String, resources: Array<String>, request: PermissionRequest)
    fun onDownloadRequested(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        spaceId: String,
        isPrivate: Boolean
    )
    fun onBlobDownloadRequested(
        dataUri: String,
        suggestedName: String,
        mimeType: String,
        spaceId: String
    )
    fun onAdBlocked(count: Long = 1L)
    fun onEstimatedBytes(bytes: Long)
    fun onFindMatches(tabId: String, activeOrdinal: Int, count: Int)
    fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideFullscreen()
    fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ): Boolean
    fun isAdBlockEnabledForHost(host: String?): Boolean
    fun isDesktopSiteForHost(host: String?): Boolean
    fun isDataSaver(): Boolean
    fun isNightMode(): Boolean
    fun textZoomPercent(): Int
    fun getSiteTextZoom(host: String?): Int = textZoomPercent()
    fun getSitePermission(host: String, isCamera: Boolean): Boolean?
    fun getSiteLocationPermission(host: String): Boolean? = null
    fun onLocationPrompt(tabId: String, origin: String, originHost: String, callback: GeolocationPermissions.Callback) {
        callback.invoke(origin, false, false)
    }
    fun getHiddenSelectorsForHost(host: String?): String = ""
    fun onElementHidden(tabId: String, host: String, selector: String) {}
    fun onPasswordSubmitted(tabId: String, host: String, username: String, password: String) {}
    fun onLinkLongPressed(tabId: String, url: String) {}
    fun getInitialScrollY(tabId: String): Int
}

object SafeWebViewFactory {

    // Desktop UA used ONLY when the user explicitly toggles Desktop site for a page.
    // Never used to spoof Google sign-in restrictions.
    private const val DESKTOP_UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

    private const val DUPLICATE_DOWNLOAD_WINDOW_MS = 2_500L

    private data class AppliedWebSettings(
        val desktopSite: Boolean,
        val dataSaver: Boolean,
        val textZoom: Int
    )

    @Volatile
    private var defaultMobileUa: String? = null
    private val recentDownloads = ConcurrentHashMap<String, Long>()
    private val appliedSettingsCache = java.util.Collections.synchronizedMap(
        java.util.WeakHashMap<WebView, AppliedWebSettings>()
    )

    private val transparentPoster: Bitmap by lazy {
        Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8)
    }

    fun applySettings(
        webView: WebView,
        desktopSite: Boolean,
        dataSaver: Boolean,
        textZoom: Int = 100
    ) {
        val normalizedZoom = if (desktopSite) (textZoom * 0.9f).toInt().coerceIn(70, 150) else textZoom.coerceIn(70, 160)
        val desired = AppliedWebSettings(desktopSite, dataSaver, normalizedZoom)
        if (appliedSettingsCache[webView] == desired) return
        appliedSettingsCache[webView] = desired
        webView.settings.apply {
            if (defaultMobileUa == null) {
                defaultMobileUa = userAgentString
            }
            val targetUa = if (desktopSite) DESKTOP_UA else defaultMobileUa
            if (userAgentString != targetUa) {
                userAgentString = targetUa
            }
            useWideViewPort = true
            loadWithOverviewMode = true
            this.textZoom = normalizedZoom
            loadsImagesAutomatically = !dataSaver
            blockNetworkImage = dataSaver
        }
    }

    fun injectDesktopViewport(webView: WebView) {
        val js = """
            (function() {
              try {
                var vp = document.querySelector('meta[name="viewport"]');
                if (!vp) {
                  vp = document.createElement('meta');
                  vp.name = 'viewport';
                  document.head.appendChild(vp);
                }
                vp.setAttribute('content', 'width=1280, initial-scale=0.35, user-scalable=yes');
              } catch (e) {}
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    /**
     * Safely opens a saved offline .mht archive strictly inside filesDir/offline_pages/.
     * Keeps allowFileAccessFromFileURLs and allowUniversalAccessFromFileURLs disabled.
     */
    fun loadOfflineArchive(context: Context, webView: WebView, archiveFile: java.io.File): Boolean {
        val offlineRoot = runCatching { java.io.File(context.filesDir, "offline_pages").canonicalPath }.getOrNull() ?: return false
        val targetPath = runCatching { archiveFile.canonicalPath }.getOrNull() ?: return false
        val normalizedPrefix = if (offlineRoot.endsWith(java.io.File.separator)) offlineRoot else offlineRoot + java.io.File.separator
        if (!targetPath.startsWith(normalizedPrefix) || !archiveFile.exists()) return false
        webView.settings.allowFileAccess = true
        webView.loadUrl("file://$targetPath")
        return true
    }

    fun injectBlobDownloadHook(webView: WebView) {
        val js = """
            (function() {
              if (window.__noirBlobHooked) return;
              window.__noirBlobHooked = true;
              document.addEventListener('click', function(e) {
                var a = e.target && e.target.closest ? e.target.closest('a[href^="blob:"]') : null;
                if (!a) return;
                var href = a.getAttribute('href');
                var name = a.getAttribute('download') || 'download';
                e.preventDefault();
                fetch(href).then(function(r){ return r.blob(); }).then(function(blob){
                  var reader = new FileReader();
                  reader.onloadend = function() {
                    if (window.NoirBlobBridge) {
                      window.NoirBlobBridge.saveBlob(reader.result, name, blob.type || '');
                    }
                  };
                  reader.readAsDataURL(blob);
                }).catch(function(){});
              }, true);
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun injectAdCosmeticCleanup(webView: WebView) {
        val js = """
            (function() {
              try {
                if (document.getElementById('__noir_ad_css')) return;
                var s = document.createElement('style');
                s.id = '__noir_ad_css';
                s.textContent = 'ins.adsbygoogle, iframe[src*="doubleclick"], iframe[src*="googlesyndication"], div[id^="google_ads_"], .ad-banner, .adsbygoogle, [data-ad-slot] { display:none !important; }';
                (document.head || document.documentElement).appendChild(s);
              } catch(e) {}
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    // ---- Media helpers for background notification & fullscreen double-tap seek ----

    fun queryActiveMediaState(webView: WebView, onResult: (isPlaying: Boolean, title: String) -> Unit) {
        val js = """
            (function() {
              var els = document.querySelectorAll('video,audio');
              for (var i = 0; i < els.length; i++) {
                if (!els[i].paused && !els[i].ended && els[i].readyState > 1) {
                  return 'PLAYING|' + (document.title || '');
                }
              }
              return 'IDLE|' + (document.title || '');
            })();
        """.trimIndent()
        runCatching {
            webView.evaluateJavascript(js) { raw ->
                val decoded = runCatching {
                    if (raw.isNullOrBlank() || raw == "null") ""
                    else org.json.JSONTokener(raw).nextValue() as? String ?: raw.trim('"')
                }.getOrDefault(raw?.trim('"').orEmpty())
                val playing = decoded.startsWith("PLAYING|")
                val title = decoded.substringAfter('|', "")
                onResult(playing, title)
            }
        }
    }

    fun toggleMediaPlayPause(webView: WebView) {
        val js = """
            (function(){
              var els = document.querySelectorAll('video,audio');
              for (var i = 0; i < els.length; i++) {
                var el = els[i];
                if (!el.paused) { el.pause(); return 'paused'; }
              }
              for (var j = 0; j < els.length; j++) {
                var el2 = els[j];
                if (el2.src || el2.currentSrc) { el2.play().catch(function(){}); return 'playing'; }
              }
              return 'none';
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun pauseAllMedia(webView: WebView) {
        val js = """
            (function(){
              document.querySelectorAll('video,audio').forEach(function(el){
                try { el.pause(); } catch(e){}
              });
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun seekActiveVideoBy(webView: WebView, deltaSeconds: Int) {
        val js = """
            (function(){
              var v = document.querySelector('video');
              if (v && isFinite(v.duration || 0)) {
                v.currentTime = Math.max(0, Math.min((v.duration || v.currentTime + 60), v.currentTime + ($deltaSeconds)));
              }
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    fun create(
        context: Context,
        tabId: String,
        initialUrl: String,
        spaceId: String,
        isPrivate: Boolean,
        savedState: Bundle?,
        callbacks: WebViewCallbacks
    ): WebView {
        val webView = object : WebView(context) {
            override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
                super.onScrollChanged(l, t, oldl, oldt)
                callbacks.onScrollChanged(tabId, t, oldt)
            }
        }.apply {
            setBackgroundColor(if (callbacks.isNightMode()) Color.BLACK else Color.WHITE)
            // Rely on the Activity's hardwareAccelerated compositor directly instead of
            // forcing an extra offscreen hardware layer buffer on the WebView.
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
        }

        // Apply real multi-profile separation via androidx.webkit ProfileStore when supported.
        // Never mixes cookies/logins between Project Spaces or Private tabs.
        ProfileManager.applyProfile(webView, spaceId, isPrivate)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            setGeolocationEnabled(true)
            @Suppress("DEPRECATION")
            saveFormData = false
            @Suppress("DEPRECATION")
            savePassword = false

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

        val initialHost = UrlUtils.extractHost(initialUrl)
        applySettings(
            webView = webView,
            desktopSite = callbacks.isDesktopSiteForHost(initialHost),
            dataSaver = callbacks.isDataSaver(),
            textZoom = callbacks.getSiteTextZoom(initialHost)
        )

        // Ensure cookies stay enabled on normal spaces (never wiped!).
        // On private tabs, cookies stay inside the isolated private profile only if multi-profile works.
        val cm = ProfileManager.cookieManagerFor(spaceId, isPrivate)
        cm.setAcceptCookie(if (isPrivate) ProfileManager.isMultiProfileSupported() else true)
        cm.setAcceptThirdPartyCookies(webView, false)

        // Scoped bridge ONLY for user-clicked blob: downloads (size-capped inside handler)
        webView.addJavascriptInterface(
            object {
                @JavascriptInterface
                fun saveBlob(dataUri: String?, fileName: String?, mimeType: String?) {
                    if (dataUri.isNullOrBlank() || dataUri.length > 20_000_000) return
                    if (!dataUri.startsWith("data:")) return
                    callbacks.onBlobDownloadRequested(
                        dataUri = dataUri,
                        suggestedName = sanitizeDownloadName(fileName.orEmpty().ifBlank { "download" }),
                        mimeType = mimeType.orEmpty(),
                        spaceId = spaceId
                    )
                }
            },
            "NoirBlobBridge"
        )

        // Bridge for distraction hider & HTTPS password save prompt (never active in private mode)
        webView.addJavascriptInterface(
            object {
                @JavascriptInterface
                fun onElementHidden(selector: String?) {
                    val clean = selector?.trim().orEmpty()
                    if (clean.isEmpty() || clean.length > 200) return
                    webView.post {
                        val host = UrlUtils.extractHost(webView.url).orEmpty()
                        if (host.isNotBlank()) {
                            callbacks.onElementHidden(tabId, host, clean)
                        }
                    }
                }

                @JavascriptInterface
                fun onPasswordSubmit(host: String?, username: String?, password: String?) {
                    if (isPrivate) return
                    val cleanHost = host?.trim()?.lowercase(Locale.US).orEmpty()
                    val cleanPass = password.orEmpty()
                    if (cleanHost.isBlank() || cleanPass.isEmpty() || cleanPass.length > 256) return
                    webView.post {
                        if (UrlUtils.isSecureUrl(webView.url)) {
                            callbacks.onPasswordSubmitted(
                                tabId = tabId,
                                host = cleanHost,
                                username = username?.trim().orEmpty().take(128),
                                password = cleanPass
                            )
                        }
                    }
                }
            },
            "NoirVaultBridge"
        )

        // Long-press link preview & action sheet
        webView.setOnLongClickListener { view ->
            val hit = (view as? WebView)?.hitTestResult ?: return@setOnLongClickListener false
            val type = hit.type
            val extra = hit.extra?.trim().orEmpty()
            if ((type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                    type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                UrlUtils.isSafeHttpUrl(extra)
            ) {
                callbacks.onLinkLongPressed(tabId, extra)
                true
            } else {
                false
            }
        }

        webView.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                callbacks.onFindMatches(tabId, activeMatchOrdinal, numberOfMatches)
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val cleanUrl = UrlUtils.stripControlChars(url.orEmpty()).trim()
            if (cleanUrl.startsWith("blob:", ignoreCase = true)) {
                val safeName = sanitizeDownloadName(URLUtil.guessFileName(cleanUrl, contentDisposition, mimeType))
                val fetchJs = """
                    (function(){
                      fetch(${org.json.JSONObject.quote(cleanUrl)})
                        .then(function(r){ return r.blob(); })
                        .then(function(b){
                          var fr = new FileReader();
                          fr.onloadend = function(){
                            if (window.NoirBlobBridge) window.NoirBlobBridge.saveBlob(fr.result, ${org.json.JSONObject.quote(safeName)}, b.type || '');
                          };
                          fr.readAsDataURL(b);
                        }).catch(function(){});
                    })();
                """.trimIndent()
                webView.evaluateJavascript(fetchJs, null)
                return@setDownloadListener
            }

            val now = System.currentTimeMillis()
            val last = recentDownloads[cleanUrl]
            if (last != null && now - last < DUPLICATE_DOWNLOAD_WINDOW_MS) {
                return@setDownloadListener
            }
            recentDownloads[cleanUrl] = now
            if (recentDownloads.size > 60) {
                recentDownloads.entries.removeIf { now - it.value > 60_000L }
            }
            callbacks.onDownloadRequested(
                url = cleanUrl,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                spaceId = spaceId,
                isPrivate = isPrivate
            )
        }

        webView.webViewClient = NoirWebViewClient(context, tabId, webView, callbacks)
        webView.webChromeClient = NoirWebChromeClient(context, tabId, callbacks)

        val restoredOk = if (savedState != null) {
            runCatching { webView.restoreState(savedState) != null }.getOrDefault(false)
        } else false

        val isOfflineSentinel = initialUrl.startsWith("file://", ignoreCase = true)
        if (!restoredOk && !isOfflineSentinel && UrlUtils.isSafeHttpUrl(initialUrl)) {
            webView.loadUrl(initialUrl)
        }

        return webView
    }

    fun resolveMimeType(fileName: String, serverMime: String?): String {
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

private class NoirWebViewClient(
    private val context: Context,
    private val tabId: String,
    private val webView: WebView,
    private val callbacks: WebViewCallbacks
) : WebViewClient() {

    @Volatile private var currentMainHost: String? = null
    @Volatile private var currentMainUrl: String? = null
    @Volatile private var mainFrameFailedUrl: String? = null
    private var pendingScrollRestore: Boolean = true

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url ?: return true
        val raw = UrlUtils.stripControlChars(uri.toString()).trim()
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()

        if (UrlUtils.isBlockedInternalScheme(raw)) return true
        if (scheme == "http" || scheme == "https") {
            if (!UrlUtils.isSafeHttpUrl(raw)) return true
            // Block forced redirects to known ad networks on sub-navigation without user gesture
            val host = UrlUtils.extractHost(raw)
            if (!request.hasGesture() && callbacks.isAdBlockEnabledForHost(currentMainHost) && AdBlocker.isBlockedHost(host)) {
                callbacks.onAdBlocked(1L)
                callbacks.onPopupBlocked(tabId)
                return true
            }
            return false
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
        if (request.isForMainFrame) {
            callbacks.onEstimatedBytes(18_000L)
            return null
        }
        val uri = request.url ?: return null
        val reqHost = uri.host
        if (callbacks.isAdBlockEnabledForHost(currentMainHost) &&
            AdBlocker.isBlockedHostForPage(reqHost, currentMainHost)
        ) {
            callbacks.onAdBlocked(1L)
            val path = uri.path?.lowercase(Locale.US).orEmpty()
            val mime = when {
                path.endsWith(".js") -> "text/javascript"
                path.endsWith(".css") -> "text/css"
                path.endsWith(".json") -> "application/json"
                else -> "text/plain"
            }
            return WebResourceResponse(mime, "utf-8", ByteArrayInputStream(ByteArray(0)))
        }
        // Lightweight per-resource estimate (since WebView doesn't expose raw socket byte counts)
        val path = uri.path?.lowercase(Locale.US).orEmpty()
        val est = when {
            path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") || path.endsWith(".webp") -> 48_000L
            path.endsWith(".js") -> 24_000L
            path.endsWith(".css") -> 12_000L
            path.endsWith(".woff2") || path.endsWith(".ttf") -> 28_000L
            else -> 6_000L
        }
        callbacks.onEstimatedBytes(est)
        return null
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank() && !url.equals("about:blank", ignoreCase = true)) {
            mainFrameFailedUrl = null
            currentMainUrl = url
            currentMainHost = UrlUtils.extractHost(url)
            if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                view.settings.allowFileAccess = false
            }
            val desktop = callbacks.isDesktopSiteForHost(currentMainHost)
            SafeWebViewFactory.applySettings(
                view,
                desktop,
                callbacks.isDataSaver(),
                callbacks.getSiteTextZoom(currentMainHost)
            )
            callbacks.onErrorCleared(tabId)
            callbacks.onPageStarted(tabId, url)
        }
        callbacks.onHistoryStateChanged(tabId, view.canGoBack(), view.canGoForward())
    }

    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
        super.doUpdateVisitedHistory(view, url, isReload)
        if (view == null || url.isNullOrBlank() || url.equals("about:blank", ignoreCase = true)) return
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
            if (!failed) {
                SafeWebViewFactory.injectBlobDownloadHook(view)
                if (callbacks.isAdBlockEnabledForHost(currentMainHost)) {
                    SafeWebViewFactory.injectAdCosmeticCleanup(view)
                }
                if (callbacks.isDesktopSiteForHost(currentMainHost)) {
                    SafeWebViewFactory.injectDesktopViewport(view)
                }
                val hidden = callbacks.getHiddenSelectorsForHost(currentMainHost)
                if (hidden.isNotBlank()) {
                    PageTools.injectHiddenSelectors(view, hidden)
                }
                if (UrlUtils.isSecureUrl(finalUrl)) {
                    PageTools.injectPasswordCaptureHook(view)
                }
                if (pendingScrollRestore) {
                    val savedY = callbacks.getInitialScrollY(tabId)
                    if (savedY > 0) {
                        view.postDelayed({
                            if (view.isAttachedToWindow) {
                                runCatching { view.scrollTo(0, savedY) }
                            }
                        }, 180L)
                    }
                    pendingScrollRestore = false
                }
            }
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

        callbacks.onPageError(tabId, PageErrorInfo(url = failedUrl, message = desc, kind = kind))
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
        // Wait for the user's explicit choice ("Go back" or "Continue") instead of auto-blocking.
        val failedUrl = request?.url?.toString() ?: view?.url.orEmpty()
        callbacks.onSafeBrowsingPrompt(tabId, failedUrl, threatType, callback)
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) detail?.didCrash() == true else true
        val prio = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) detail?.rendererPriorityAtExit() else null
        BrowserDiagnostics.recordRendererCrash(tabId, didCrash, prio)
        callbacks.onRendererCrashed(tabId, view ?: webView)
        return true
    }
}

private class NoirWebChromeClient(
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
        val req = request ?: return
        val resources = req.resources ?: run { req.deny(); return }
        val wantsVideo = PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources
        val wantsAudio = PermissionRequest.RESOURCE_AUDIO_CAPTURE in resources
        if (!wantsVideo && !wantsAudio) {
            req.deny()
            return
        }
        val host = req.origin?.host?.lowercase(Locale.US).orEmpty()
        val camSetting = if (wantsVideo) callbacks.getSitePermission(host, isCamera = true) else true
        val micSetting = if (wantsAudio) callbacks.getSitePermission(host, isCamera = false) else true
        val hasOsCam = !wantsVideo || androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasOsMic = !wantsAudio || androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (camSetting == true && micSetting == true && hasOsCam && hasOsMic) {
            req.grant(resources)
        } else if (camSetting == false || micSetting == false) {
            req.deny()
        } else {
            callbacks.onPermissionPrompt(tabId, host, resources, req)
        }
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        val cb = callback ?: return
        val orig = origin.orEmpty()
        val host = UrlUtils.extractHost(orig).orEmpty()
        val setting = if (host.isNotBlank()) callbacks.getSiteLocationPermission(host) else null
        val hasOsLoc = androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        when {
            setting == false -> cb.invoke(orig, false, false)
            setting == true && hasOsLoc -> cb.invoke(orig, true, false)
            else -> callbacks.onLocationPrompt(tabId, orig, host, cb)
        }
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
                callbacks.onAdBlocked(1L)
                callbacks.onPopupBlocked(tabId)
            }
            return false
        }

        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: run {
            callbacks.onPopupBlocked(tabId)
            return false
        }

        return runCatching {
            val interceptor = WebView(context).apply {
                settings.javaScriptEnabled = false
                settings.loadsImagesAutomatically = false
                settings.blockNetworkImage = true
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
            }
            var destroyed = false
            val destroyOnce = {
                if (!destroyed) {
                    destroyed = true
                    interceptor.post {
                        runCatching {
                            interceptor.onPause()
                            interceptor.stopLoading()
                            interceptor.removeAllViews()
                            interceptor.destroy()
                        }
                    }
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
                        callbacks.onAdBlocked(1L)
                        callbacks.onPopupBlocked(tabId)
                    }
                    destroyOnce()
                    return true
                }

                override fun onRenderProcessGone(wv: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                    destroyOnce()
                    return true
                }
            }
            transport.webView = interceptor
            resultMsg.sendToTarget()
            interceptor.postDelayed(destroyOnce, 4_000L)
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
