package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

interface WebHostCallbacks {
    fun isShieldEnabledForHost(host: String): Boolean
    fun isDesktopEnabledForHost(host: String): Boolean
    fun getZoomForHost(host: String): Int
    fun isDarkTheme(): Boolean
    fun onTrackerBlocked()
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String, scrollY: Int)
    fun onProgress(tabId: String, progress: Int)
    fun onTitle(tabId: String, title: String)
    fun onNavigationState(tabId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onScroll(tabId: String, scrollY: Int, oldScrollY: Int)
    fun onPageError(tabId: String, isOffline: Boolean, description: String)
    fun onRendererCrashed(tabId: String)
    fun onSslBlocked(host: String)
    fun onDownload(url: String, contentDisposition: String?, mimeType: String?)
    fun onOpenNewWindow(url: String, isPrivate: Boolean)
    fun onPermissionRequest(host: String, wantsCamera: Boolean, wantsMic: Boolean, onDecision: (Boolean) -> Unit)
    fun onLocationRequest(host: String, origin: String, callback: GeolocationPermissions.Callback)
    fun onShowFileChooser(callback: ValueCallback<Array<android.net.Uri>>): Boolean
    fun onEnterFullscreen(view: View, exit: () -> Unit)
    fun onExitFullscreen()
}

/**
 * Manages live hardware-accelerated WebView instances, memory-friendly sleeping of background tabs,
 * isolated private profiles (when WebViewFeature.MULTI_PROFILE is available), and LRU preview thumbnails.
 */
class WebEngineManager(
    private val context: Context,
    private val callbacks: WebHostCallbacks
) {
    private val liveViews = LinkedHashMap<String, WebView>(8, 0.75f, true)
    private val savedStates = HashMap<String, Bundle>()

    private val maxThumbBytes = 6 * 1024 * 1024 // 6 MB cap for tab overview previews
    private val thumbnails = object : LruCache<String, Bitmap>(maxThumbBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }

    fun getOrCreate(tabId: String, url: String, isPrivate: Boolean): WebView {
        liveViews[tabId]?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        evictIfNeeded(keepTabId = tabId)

        val view = WebClientFactory.create(
            context = context,
            tabId = tabId,
            isPrivate = isPrivate,
            callbacks = callbacks
        )

        applyProfileIfSupported(view, isPrivate)

        val saved = savedStates.remove(tabId)
        if (saved != null && !isPrivate) {
            view.restoreState(saved)
        } else if (url.isNotBlank()) {
            view.loadUrl(url)
        }

        liveViews[tabId] = view
        return view
    }

    fun peek(tabId: String?): WebView? = if (tabId == null) null else liveViews[tabId]

    fun getThumbnail(tabId: String): Bitmap? = thumbnails.get(tabId)

    fun captureThumbnail(tabId: String) {
        val wv = liveViews[tabId] ?: return
        if (wv.width <= 0 || wv.height <= 0) return
        runCatching {
            val scale = (360f / wv.width.toFloat()).coerceIn(0.2f, 0.55f)
            val tw = (wv.width * scale).toInt().coerceAtLeast(1)
            val th = (wv.height * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(tw, th, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            wv.draw(canvas)
            thumbnails.put(tabId, bmp)
        }
    }

    fun suspendBackgroundExcept(activeTabId: String?) {
        liveViews.forEach { (id, wv) ->
            if (id != activeTabId) {
                wv.onPause()
            } else {
                wv.onResume()
            }
        }
    }

    fun applySettingsToAll(darkBg: Int) {
        liveViews.values.forEach { wv ->
            wv.setBackgroundColor(darkBg)
            val host = com.example.core.UrlResolver.extractHost(wv.url)
            WebClientFactory.applyWebSettings(
                wv,
                desktop = callbacks.isDesktopEnabledForHost(host),
                zoomPercent = callbacks.getZoomForHost(host)
            )
        }
    }

    fun destroyTab(tabId: String, isPrivate: Boolean) {
        thumbnails.remove(tabId)
        savedStates.remove(tabId)
        val wv = liveViews.remove(tabId) ?: return
        destroyView(wv)
        if (isPrivate && liveViews.isEmpty()) {
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    fun onTrimMemory() {
        thumbnails.trimToSize(maxThumbBytes / 3)
        val toSleep = liveViews.keys.take((liveViews.size - 1).coerceAtLeast(0)).toList()
        toSleep.forEach { id ->
            val wv = liveViews[id] ?: return@forEach
            if (wv.parent == null) {
                val bundle = Bundle()
                runCatching { wv.saveState(bundle) }
                savedStates[id] = bundle
                liveViews.remove(id)
                destroyView(wv)
            }
        }
    }

    fun clearWebsiteData() {
        liveViews.values.forEach { it.clearCache(true) }
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        savedStates.clear()
    }

    fun destroyAll() {
        liveViews.values.forEach { destroyView(it) }
        liveViews.clear()
        savedStates.clear()
        thumbnails.evictAll()
    }

    private fun evictIfNeeded(keepTabId: String) {
        val maxLive = 4
        while (liveViews.size >= maxLive) {
            val oldestKey = liveViews.keys.firstOrNull { it != keepTabId } ?: break
            val view = liveViews.remove(oldestKey) ?: break
            val bundle = Bundle()
            runCatching { view.saveState(bundle) }
            savedStates[oldestKey] = bundle
            destroyView(view)
        }
    }

    private fun applyProfileIfSupported(view: WebView, isPrivate: Boolean) {
        if (!isPrivate) return
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                val store = ProfileStore.getInstance()
                val profile = store.getOrCreateProfile("vela_private")
                WebViewCompat.setProfile(view, profile.name)
            }
        }
    }

    private fun destroyView(wv: WebView) {
        runCatching {
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.loadUrl("about:blank")
            wv.clearHistory()
            wv.destroy()
        }
    }
}
