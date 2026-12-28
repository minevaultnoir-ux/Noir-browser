package com.example.browser

import android.content.Context
import android.os.Bundle
import android.os.Parcel
import android.view.ViewGroup
import android.webkit.WebView
import java.io.File
import java.util.LinkedHashMap

/**
 * Lightweight LRU WebView pool: keeps at most [maxLive] (4) pages alive in memory
 * so Split Screen (2 active tabs) never evicts its partner.
 * Supports real back/forward history & scroll state serialization to disk.
 */
class WebViewPool(
    private val context: Context,
    private val maxLive: Int = 4,
    private val creator: (tabId: String, url: String, spaceId: String, isPrivate: Boolean, savedState: Bundle?) -> WebView
) {
    private val pool = LinkedHashMap<String, WebView>(maxLive + 1, 0.75f, true)
    private val tabPrivacy = mutableMapOf<String, Boolean>()
    private var activeTabIds: Set<String> = emptySet()
    private var isHostResumed: Boolean = true
    private var allowBackgroundMedia: Boolean = false

    private val stateDir: File by lazy {
        File(context.filesDir, "tab_states").apply { if (!exists()) mkdirs() }
    }

    fun setActiveTabs(tabIds: Set<String>) {
        activeTabIds = tabIds
        updatePlaybackStates()
    }

    fun setActiveTab(tabId: String?) {
        activeTabIds = if (tabId != null) setOf(tabId) else emptySet()
        updatePlaybackStates()
    }

    fun setHostResumed(resumed: Boolean) {
        isHostResumed = resumed
        updatePlaybackStates()
    }

    fun setAllowBackgroundMedia(allow: Boolean) {
        allowBackgroundMedia = allow
        updatePlaybackStates()
    }

    fun getOrCreate(
        tabId: String,
        url: String,
        spaceId: String,
        isPrivate: Boolean,
        statePath: String = ""
    ): WebView {
        pool[tabId]?.let { existing ->
            if (tabId in activeTabIds && isHostResumed) {
                runCatching {
                    existing.onResume()
                    existing.resumeTimers()
                }
            }
            return existing
        }
        evictIfNeeded()
        val fallbackStatePath = if (!isPrivate && statePath.isBlank()) {
            val safeName = tabId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            File(stateDir, "$safeName.state").takeIf { it.exists() }?.absolutePath.orEmpty()
        } else statePath
        val restored = if (!isPrivate && fallbackStatePath.isNotBlank()) readStateBundle(fallbackStatePath) else null
        val wv = creator(tabId, url, spaceId, isPrivate, restored)
        pool[tabId] = wv
        tabPrivacy[tabId] = isPrivate
        updatePlaybackStates()
        return wv
    }

    fun peek(tabId: String): WebView? = pool[tabId]

    fun pauseInactiveTabs() {
        pool.forEach { (id, wv) ->
            val keepAwake = (id in activeTabIds) && (isHostResumed || allowBackgroundMedia)
            if (!keepAwake) {
                runCatching { wv.onPause() }
            }
        }
    }

    fun pauseAll() {
        pool.values.forEach { wv -> runCatching { wv.onPause() } }
    }

    fun resumeActiveTabs() {
        activeTabIds.forEach { id ->
            pool[id]?.let { wv ->
                runCatching {
                    wv.onResume()
                    wv.resumeTimers()
                }
            }
        }
    }

    fun applyToAllLive(block: (WebView) -> Unit) {
        pool.values.forEach { wv -> runCatching { block(wv) } }
    }

    fun saveTabState(tabId: String, isPrivate: Boolean): String {
        if (isPrivate) return ""
        val wv = pool[tabId] ?: return ""
        return runCatching {
            val bundle = Bundle()
            wv.saveState(bundle)
            val parcel = Parcel.obtain()
            try {
                bundle.writeToParcel(parcel, 0)
                val bytes = parcel.marshall()
                // Guard against huge state bundles hurting startup or disk
                if (bytes.size > 1_500_000) return ""
                val safeName = tabId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val file = File(stateDir, "$safeName.state")
                file.writeBytes(bytes)
                file.absolutePath
            } finally {
                parcel.recycle()
            }
        }.getOrDefault("")
    }

    fun deleteStateFile(tabId: String) {
        runCatching {
            val safeName = tabId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(stateDir, "$safeName.state")
            if (file.exists()) file.delete()
        }
    }

    fun clearAllStateFiles() {
        runCatching {
            stateDir.listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    private fun readStateBundle(path: String): Bundle? {
        return runCatching {
            val file = File(path)
            if (!file.exists() || file.length() <= 0L || file.length() > 2_000_000L) return null
            val bytes = file.readBytes()
            val parcel = Parcel.obtain()
            try {
                parcel.unmarshall(bytes, 0, bytes.size)
                parcel.setDataPosition(0)
                Bundle.CREATOR.createFromParcel(parcel)
            } finally {
                parcel.recycle()
            }
        }.getOrNull()
    }

    fun removeAndDestroy(tabId: String) {
        tabPrivacy.remove(tabId)
        pool.remove(tabId)?.let { safelyDestroy(it) }
    }

    fun recreateForTab(
        tabId: String,
        url: String,
        spaceId: String,
        isPrivate: Boolean
    ): WebView {
        tabPrivacy.remove(tabId)
        pool.remove(tabId)?.let { safelyDestroy(it) }
        evictIfNeeded()
        val wv = creator(tabId, url, spaceId, isPrivate, null)
        pool[tabId] = wv
        tabPrivacy[tabId] = isPrivate
        updatePlaybackStates()
        return wv
    }

    /**
     * Clears HTTP/disk cache ONLY — never touches cookies, logins, or site storage.
     */
    fun clearCacheOnly() {
        pool.values.forEach { wv ->
            runCatching { wv.clearCache(true) }
        }
        runCatching {
            context.cacheDir?.deleteRecursively()
            context.cacheDir?.mkdirs()
        }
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
        val toEvict = pool.keys.filter { it !in activeTabIds }.toList()
        toEvict.forEach { id ->
            tabPrivacy.remove(id)
            pool.remove(id)?.let { safelyDestroy(it) }
        }
    }

    fun destroyAll() {
        val all = pool.values.toList()
        pool.clear()
        tabPrivacy.clear()
        all.forEach { safelyDestroy(it) }
    }

    private fun updatePlaybackStates() {
        pool.forEach { (id, wv) ->
            runCatching {
                val keepAwake = (id in activeTabIds) && (isHostResumed || allowBackgroundMedia)
                if (keepAwake) {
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
            val victim = pool.entries.firstOrNull { it.key !in activeTabIds }
                ?: pool.entries.firstOrNull()
                ?: break
            val isVictimPrivate = tabPrivacy[victim.key] ?: false
            if (!isVictimPrivate) {
                saveTabState(victim.key, isPrivate = false)
            }
            tabPrivacy.remove(victim.key)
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
