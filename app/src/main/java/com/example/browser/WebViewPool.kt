package com.example.browser

import android.view.ViewGroup
import android.webkit.WebView
import java.util.LinkedHashMap

/**
 * Very lightweight LRU WebView pool: keeps at most [maxLive] (3) pages alive in memory.
 * Older tabs are destroyed to free RAM and simply reload their URL when reopened.
 */
class WebViewPool(
    private val maxLive: Int = 3,
    private val creator: (tabId: String, url: String, isPrivate: Boolean) -> WebView
) {
    private val pool = LinkedHashMap<String, WebView>(maxLive + 1, 0.75f, true)
    private var activeTabId: String? = null

    fun setActiveTab(tabId: String?) {
        activeTabId = tabId
    }

    fun getOrCreate(tabId: String, url: String, isPrivate: Boolean): WebView {
        pool[tabId]?.let { return it }
        evictIfNeeded()
        val wv = creator(tabId, url, isPrivate)
        pool[tabId] = wv
        return wv
    }

    fun peek(tabId: String): WebView? = pool[tabId]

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
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
        }
    }
}
