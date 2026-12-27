package com.example.browser

import android.view.ViewGroup
import android.webkit.WebView
import java.util.LinkedHashMap

/**
 * Lightweight LRU WebView pool: keeps at most [maxLive] (3) pages alive in memory.
 * Properly pauses inactive tabs to stop background CPU/video drain and releases
 * WebChromeClient/views cleanly on destruction to prevent memory leaks.
 */
class WebViewPool(
    private val maxLive: Int = 3,
    private val creator: (tabId: String, url: String, isPrivate: Boolean) -> WebView
) {
    private val pool = LinkedHashMap<String, WebView>(maxLive + 1, 0.75f, true)
    private var activeTabId: String? = null
    private var isHostResumed: Boolean = true

    fun setActiveTab(tabId: String?) {
        activeTabId = tabId
        updatePlaybackStates()
    }

    fun setHostResumed(resumed: Boolean) {
        isHostResumed = resumed
        updatePlaybackStates()
    }

    fun getOrCreate(tabId: String, url: String, isPrivate: Boolean): WebView {
        pool[tabId]?.let { existing ->
            if (tabId == activeTabId && isHostResumed) {
                runCatching { existing.onResume() }
            }
            return existing
        }
        evictIfNeeded()
        val wv = creator(tabId, url, isPrivate)
        pool[tabId] = wv
        updatePlaybackStates()
        return wv
    }

    fun peek(tabId: String): WebView? = pool[tabId]

    fun pauseInactiveTabs() {
        pool.forEach { (id, wv) ->
            if (id != activeTabId || !isHostResumed) {
                runCatching { wv.onPause() }
            }
        }
    }

    fun pauseAll() {
        pool.values.forEach { wv -> runCatching { wv.onPause() } }
    }

    fun resumeActiveTab() {
        val activeId = activeTabId ?: return
        pool[activeId]?.let { wv ->
            runCatching {
                wv.onResume()
                wv.resumeTimers()
            }
        }
    }

    fun applyToAllLive(block: (WebView) -> Unit) {
        pool.values.forEach { wv -> runCatching { block(wv) } }
    }

    fun removeAndDestroy(tabId: String) {
        pool.remove(tabId)?.let { safelyDestroy(it) }
    }

    fun recreateForTab(tabId: String, url: String, isPrivate: Boolean): WebView {
        pool.remove(tabId)?.let { safelyDestroy(it) }
        evictIfNeeded()
        val wv = creator(tabId, url, isPrivate)
        pool[tabId] = wv
        updatePlaybackStates()
        return wv
    }

    fun clearCachesAndHistory() {
        pool.values.forEach { wv ->
            runCatching {
                wv.clearCache(true)
                wv.clearHistory()
                wv.clearFormData()
            }
        }
    }

    fun onTrimMemory() {
        val toEvict = pool.keys.filter { it != activeTabId }.toList()
        toEvict.forEach { id -> pool.remove(id)?.let { safelyDestroy(it) } }
    }

    fun destroyAll() {
        val all = pool.values.toList()
        pool.clear()
        all.forEach { safelyDestroy(it) }
    }

    private fun updatePlaybackStates() {
        pool.forEach { (id, wv) ->
            runCatching {
                if (isHostResumed && id == activeTabId) {
                    wv.onResume()
                    wv.resumeTimers()
                } else {
                    wv.onPause()
                }
            }
        }
    }

    private fun evictIfNeeded() {
        while (pool.size >= maxLive) {
            val victim = pool.entries.firstOrNull { it.key != activeTabId }
                ?: pool.entries.firstOrNull()
                ?: break
            pool.remove(victim.key)
            safelyDestroy(victim.value)
        }
    }

    private fun safelyDestroy(webView: WebView) {
        runCatching {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.onPause()
            webView.stopLoading()
            webView.webChromeClient = null
            webView.setDownloadListener(null)
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.removeAllViews()
            webView.destroy()
        }
    }
}
