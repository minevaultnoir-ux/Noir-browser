package com.example.browser

import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcel
import android.view.ViewGroup
import android.webkit.WebView
import java.io.File
import java.util.LinkedHashMap
import java.util.concurrent.Executors

/**
 * Lightweight LRU WebView pool optimized for memory, battery, and smooth tab switching:
 * - Keeps at most [maxLive] (4) tabs alive in memory (supports Split Screen's 2 simultaneous tabs).
 * - Deduplicates onPause()/onResume() IPC calls via [pausedIds].
 * - Sets renderer priority policy (API 26+) so Android protects the active tab first.
 * - Serializes tab state parcels on the calling thread and writes them atomically on a single IO thread.
 * - Safely pauses global WebView timers ONLY when backgrounded with no active media playback.
 */
class WebViewPool(
    private val context: Context,
    private val maxLive: Int = 4,
    private val creator: (tabId: String, url: String, spaceId: String, isPrivate: Boolean, savedState: Bundle?) -> WebView
) {
    private val pool = LinkedHashMap<String, WebView>(maxLive + 1, 0.75f, true)
    private val tabPrivacy = mutableMapOf<String, Boolean>()
    private val pausedIds = mutableSetOf<String>()
    private val thumbnails = LinkedHashMap<String, android.graphics.Bitmap>(12, 0.75f, true)
    private var activeTabIds: Set<String> = emptySet()
    private var isHostResumed: Boolean = true
    private var allowBackgroundMedia: Boolean = false
    private var timersPaused: Boolean = false

    private val stateIoExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "noir-tab-state-io").apply { isDaemon = true }
    }

    private val stateDir: File by lazy {
        File(context.filesDir, "tab_states").apply { if (!exists()) mkdirs() }
    }

    val liveCount: Int get() = pool.size

    fun setActiveTabs(tabIds: Set<String>) {
        if (activeTabIds == tabIds) return
        activeTabIds = tabIds
        updatePlaybackStates()
    }

    fun setActiveTab(tabId: String?) {
        setActiveTabs(if (tabId != null) setOf(tabId) else emptySet())
    }

    fun setHostResumed(resumed: Boolean) {
        if (isHostResumed == resumed) return
        isHostResumed = resumed
        updatePlaybackStates()
    }

    fun setAllowBackgroundMedia(allow: Boolean) {
        if (allowBackgroundMedia == allow) return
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
                resumeIfPaused(tabId, existing)
                ensureTimersResumed(existing)
            }
            return existing
        }
        evictIfNeeded()
        val fallbackStatePath = if (!isPrivate && statePath.isBlank()) {
            val safeName = safeStateName(tabId)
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

    fun getThumbnail(tabId: String): android.graphics.Bitmap? = thumbnails[tabId]

    fun captureThumbnail(tabId: String): android.graphics.Bitmap? {
        val wv = pool[tabId] ?: return thumbnails[tabId]
        val bmp = PageTools.captureThumbnail(wv) ?: return thumbnails[tabId]
        val old = thumbnails.put(tabId, bmp)
        if (old != null && old !== bmp && !old.isRecycled) {
            runCatching { old.recycle() }
        }
        while (thumbnails.size > 16) {
            val eldest = thumbnails.entries.firstOrNull() ?: break
            thumbnails.remove(eldest.key)
            if (!eldest.value.isRecycled) runCatching { eldest.value.recycle() }
        }
        return bmp
    }

    fun pauseInactiveTabs() {
        pool.forEach { (id, wv) ->
            val keepAwake = (id in activeTabIds) && (isHostResumed || allowBackgroundMedia)
            if (!keepAwake) pauseIfActive(id, wv)
        }
    }

    fun pauseAll() {
        pool.forEach { (id, wv) -> pauseIfActive(id, wv) }
    }

    fun resumeActiveTabs() {
        activeTabIds.forEach { id ->
            pool[id]?.let { wv ->
                ensureTimersResumed(wv)
                resumeIfPaused(id, wv)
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
            val bytes = try {
                bundle.writeToParcel(parcel, 0)
                val raw = parcel.marshall()
                if (raw.size > 1_500_000) return ""
                raw
            } finally {
                parcel.recycle()
            }
            val target = File(stateDir, "${safeStateName(tabId)}.state")
            // Atomic async write keeps main thread smooth and prevents half-written state files
            stateIoExecutor.execute {
                runCatching {
                    val tmp = File(stateDir, "${safeStateName(tabId)}.state.tmp")
                    tmp.writeBytes(bytes)
                    if (!tmp.renameTo(target)) {
                        target.writeBytes(bytes)
                        tmp.delete()
                    }
                }
            }
            target.absolutePath
        }.getOrDefault("")
    }

    fun deleteStateFile(tabId: String) {
        val safeName = safeStateName(tabId)
        stateIoExecutor.execute {
            runCatching {
                File(stateDir, "$safeName.state").takeIf { it.exists() }?.delete()
                File(stateDir, "$safeName.state.tmp").takeIf { it.exists() }?.delete()
            }
        }
    }

    fun clearAllStateFiles() {
        stateIoExecutor.execute {
            runCatching {
                stateDir.listFiles()?.forEach { runCatching { it.delete() } }
            }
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
        pausedIds.remove(tabId)
        thumbnails.remove(tabId)?.let { if (!it.isRecycled) runCatching { it.recycle() } }
        pool.remove(tabId)?.let { safelyDestroy(it) }
    }

    fun recreateForTab(
        tabId: String,
        url: String,
        spaceId: String,
        isPrivate: Boolean
    ): WebView {
        tabPrivacy.remove(tabId)
        pausedIds.remove(tabId)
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
        stateIoExecutor.execute {
            runCatching {
                context.cacheDir?.deleteRecursively()
                context.cacheDir?.mkdirs()
            }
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

    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int = ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
        BrowserDiagnostics.recordMemoryTrim(level)
        if (level < ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE &&
            level != ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            return
        }
        // Save and release all inactive background WebViews cleanly before Android kills the process
        val toEvict = pool.keys.filter { it !in activeTabIds }.toList()
        toEvict.forEach { id ->
            if (tabPrivacy[id] != true) {
                saveTabState(id, isPrivate = false)
            }
            tabPrivacy.remove(id)
            pausedIds.remove(id)
            pool.remove(id)?.let { safelyDestroy(it) }
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            thumbnails.values.forEach { if (!it.isRecycled) runCatching { it.recycle() } }
            thumbnails.clear()
        }
        if (!isHostResumed && !allowBackgroundMedia) {
            pool.entries.firstOrNull()?.value?.let { ensureTimersPaused(it) }
        }
    }

    fun destroyAll() {
        val all = pool.values.toList()
        pool.clear()
        tabPrivacy.clear()
        pausedIds.clear()
        thumbnails.values.forEach { if (!it.isRecycled) runCatching { it.recycle() } }
        thumbnails.clear()
        all.forEach { safelyDestroy(it) }
        stateIoExecutor.shutdown()
    }

    private fun updatePlaybackStates() {
        val anyKeepAwake = pool.keys.any { (it in activeTabIds) && (isHostResumed || allowBackgroundMedia) }
        val firstWv = pool.values.firstOrNull()
        if (anyKeepAwake || isHostResumed) {
            if (firstWv != null) ensureTimersResumed(firstWv)
        } else if (firstWv != null && !allowBackgroundMedia) {
            ensureTimersPaused(firstWv)
        }

        pool.forEach { (id, wv) ->
            val keepAwake = (id in activeTabIds) && (isHostResumed || allowBackgroundMedia)
            if (keepAwake) {
                resumeIfPaused(id, wv)
                applyRendererPriority(wv, important = true)
            } else {
                pauseIfActive(id, wv)
                applyRendererPriority(wv, important = false)
            }
        }
    }

    private fun pauseIfActive(id: String, wv: WebView) {
        if (pausedIds.add(id)) {
            runCatching { wv.onPause() }
        }
    }

    private fun resumeIfPaused(id: String, wv: WebView) {
        if (pausedIds.remove(id)) {
            runCatching { wv.onResume() }
        }
    }

    private fun ensureTimersPaused(wv: WebView) {
        if (!timersPaused) {
            timersPaused = true
            runCatching { wv.pauseTimers() }
        }
    }

    private fun ensureTimersResumed(wv: WebView) {
        if (timersPaused) {
            timersPaused = false
            runCatching { wv.resumeTimers() }
        }
    }

    private fun applyRendererPriority(wv: WebView, important: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                wv.setRendererPriorityPolicy(
                    if (important) WebView.RENDERER_PRIORITY_IMPORTANT else WebView.RENDERER_PRIORITY_WAIVED,
                    true
                )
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
            pausedIds.remove(victim.key)
            pool.remove(victim.key)
            safelyDestroy(victim.value)
        }
    }

    private fun safelyDestroy(webView: WebView) {
        runCatching {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.onPause()
            webView.stopLoading()
            webView.removeJavascriptInterface("NoirBlobBridge")
            webView.removeJavascriptInterface("NoirVaultBridge")
            webView.setDownloadListener(null)
            webView.setFindListener(null)
            webView.webChromeClient = null
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.removeAllViews()
            webView.destroy()
        }
    }

    private fun safeStateName(tabId: String): String =
        tabId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
}
