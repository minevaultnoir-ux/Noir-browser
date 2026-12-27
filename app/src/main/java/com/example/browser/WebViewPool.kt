package com.example.browser

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import android.os.Parcel
import android.view.ViewGroup
import android.webkit.WebView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.LinkedHashMap

data class WebViewPoolStatus(
    val liveCount: Int = 0,
    val maxLive: Int = 5,
    val isLowRamDevice: Boolean = false,
    val savedCount: Int = 0
)

/**
 * Access-ordered LRU pool keeping at most 3 live WebViews on low-RAM devices
 * and 5 otherwise. Evicted WebViews serialize state Bundles to app-private storage
 * with canonical path confinement and clear cleanly when browsing data is wiped.
 */
class WebViewPool(
    private val context: Context,
    private val creator: (cardId: String, savedState: Bundle?, fallbackUrl: String) -> WebView
) {
    private val stateDir: File = File(context.filesDir, "wv_state").apply { mkdirs() }
    private val stateDirCanonical: String = runCatching { stateDir.canonicalPath }.getOrDefault(stateDir.absolutePath)

    val isLowRamDevice: Boolean = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice ?: false
    }.getOrDefault(false)

    val maxLive: Int = if (isLowRamDevice) 3 else 5

    private val pool = LinkedHashMap<String, WebView>(maxLive + 2, 0.75f, true)
    private val savedStateIds = mutableSetOf<String>()
    private val protectedIds = mutableSetOf<String>()

    private val _status = MutableStateFlow(
        WebViewPoolStatus(liveCount = 0, maxLive = maxLive, isLowRamDevice = isLowRamDevice, savedCount = 0)
    )
    val status: StateFlow<WebViewPoolStatus> = _status.asStateFlow()

    init {
        stateDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".bin")) {
                savedStateIds.add(file.name.removeSuffix(".bin"))
            }
        }
        emitStatus()
    }

    fun setProtectedCards(ids: Set<String>) {
        protectedIds.clear()
        protectedIds.addAll(ids)
        evictIfNeeded()
    }

    fun getOrCreate(cardId: String, fallbackUrl: String): WebView {
        val existing = pool[cardId]
        if (existing != null) {
            return existing
        }
        evictIfNeeded(reserveOneSlot = true)
        val restored = readSavedState(cardId)
        val webView = creator(cardId, restored, fallbackUrl)
        pool[cardId] = webView
        emitStatus()
        return webView
    }

    fun peek(cardId: String): WebView? = pool[cardId]

    fun saveCardState(cardId: String) {
        val wv = pool[cardId] ?: return
        persistWebViewState(cardId, wv)
    }

    fun saveAllStates() {
        pool.forEach { (id, wv) -> persistWebViewState(id, wv) }
        emitStatus()
    }

    fun handleRendererCrash(cardId: String, crashedView: WebView?) {
        val tracked = pool.remove(cardId)
        val target = crashedView ?: tracked
        target?.let { safelyDestroy(it) }
        deleteSavedState(cardId)
        emitStatus()
    }

    fun removeAndDestroy(cardId: String, deleteState: Boolean = true) {
        pool.remove(cardId)?.let { safelyDestroy(it) }
        if (deleteState) deleteSavedState(cardId)
        emitStatus()
    }

    fun recreateForCard(cardId: String, url: String): WebView {
        pool.remove(cardId)?.let { safelyDestroy(it) }
        deleteSavedState(cardId)
        val wv = creator(cardId, null, url)
        pool[cardId] = wv
        evictIfNeeded()
        emitStatus()
        return wv
    }

    fun clearCaches() {
        pool.values.forEach { wv ->
            runCatching {
                wv.clearCache(true)
                wv.clearFormData()
            }
        }
    }

    /** Wipes all saved WebView state bundles and clears in-memory tab back/forward history. */
    fun clearAllSavedStates() {
        pool.values.forEach { wv ->
            runCatching {
                wv.clearHistory()
                wv.clearFormData()
            }
        }
        savedStateIds.clear()
        runCatching {
            stateDir.listFiles()?.forEach { file ->
                if (file.canonicalPath.startsWith(stateDirCanonical + File.separator)) {
                    file.delete()
                }
            }
        }
        emitStatus()
    }

    fun onTrimMemory() {
        val toEvict = pool.keys.filter { it !in protectedIds }.toList()
        toEvict.forEach { id ->
            val wv = pool.remove(id) ?: return@forEach
            persistWebViewState(id, wv)
            safelyDestroy(wv)
        }
        emitStatus()
    }

    fun destroyAll() {
        saveAllStates()
        val copy = pool.values.toList()
        pool.clear()
        copy.forEach { safelyDestroy(it) }
        emitStatus()
    }

    private fun evictIfNeeded(reserveOneSlot: Boolean = false) {
        val limit = if (reserveOneSlot) (maxLive - 1).coerceAtLeast(1) else maxLive
        while (pool.size > limit) {
            val victimEntry = pool.entries.firstOrNull { it.key !in protectedIds }
                ?: pool.entries.firstOrNull()
                ?: break
            val victimId = victimEntry.key
            val victimView = victimEntry.value
            pool.remove(victimId)
            persistWebViewState(victimId, victimView)
            safelyDestroy(victimView)
        }
        emitStatus()
    }

    private fun persistWebViewState(cardId: String, webView: WebView) {
        runCatching {
            val file = stateFileFor(cardId) ?: return
            val bundle = Bundle()
            val list = webView.saveState(bundle)
            if (list != null && !bundle.isEmpty) {
                val parcel = Parcel.obtain()
                try {
                    bundle.writeToParcel(parcel, 0)
                    val bytes = parcel.marshall()
                    if (bytes.size <= MAX_STATE_BYTES) {
                        file.writeBytes(bytes)
                        savedStateIds.add(cardId)
                    }
                } finally {
                    parcel.recycle()
                }
            }
        }
    }

    private fun readSavedState(cardId: String): Bundle? {
        val file = stateFileFor(cardId) ?: return null
        if (!file.exists()) return null
        return runCatching {
            val bytes = file.readBytes()
            if (bytes.isEmpty() || bytes.size > MAX_STATE_BYTES) return null
            val parcel = Parcel.obtain()
            try {
                parcel.unmarshall(bytes, 0, bytes.size)
                parcel.setDataPosition(0)
                val bundle = Bundle.CREATOR.createFromParcel(parcel)
                bundle.classLoader = WebViewPool::class.java.classLoader
                bundle
            } finally {
                parcel.recycle()
            }
        }.getOrNull()
    }

    private fun deleteSavedState(cardId: String) {
        savedStateIds.remove(cardId)
        runCatching {
            val file = stateFileFor(cardId) ?: return
            if (file.exists()) file.delete()
        }
    }

    /** Confines saved state file paths strictly inside wv_state/ directory. */
    private fun stateFileFor(cardId: String): File? {
        val safeName = cardId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        if (safeName.isEmpty()) return null
        val candidate = File(stateDir, "$safeName.bin")
        val resolved = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        return if (resolved.startsWith(stateDirCanonical + File.separator)) candidate else null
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

    private fun emitStatus() {
        _status.value = WebViewPoolStatus(
            liveCount = pool.size,
            maxLive = maxLive,
            isLowRamDevice = isLowRamDevice,
            savedCount = savedStateIds.size
        )
    }

    companion object {
        private const val MAX_STATE_BYTES = 2 * 1024 * 1024 // 2 MB cap per card state
    }
}
