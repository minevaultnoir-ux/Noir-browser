package com.example.browser

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.Log
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight runtime diagnostics tracking real application stability events
 * (renderer crashes, memory trims, WebView lifecycle health) while clearly
 * distinguishing emulator-only graphics/WebView driver messages from app defects.
 */
object BrowserDiagnostics {

    private const val TAG = "NoirDiagnostics"

    private val rendererCrashCount = AtomicInteger(0)
    private val memoryTrimCount = AtomicInteger(0)
    private val webViewInitErrorCount = AtomicInteger(0)
    private val lastTrimLevel = AtomicInteger(0)
    private val lastEventTimestamp = AtomicLong(0L)

    @Volatile
    var lastErrorSummary: String = ""
        private set

    fun isLikelyEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val product = Build.PRODUCT.orEmpty().lowercase()
        val hardware = Build.HARDWARE.orEmpty().lowercase()
        return fingerprint.contains("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("emulator") ||
            model.contains("sdk_gphone") ||
            product.contains("sdk") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    fun isLowRamDevice(context: Context): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.isLowRamDevice == true
        }.getOrDefault(false)
    }

    fun recordRendererCrash(tabId: String, didCrash: Boolean, priorityAtExit: Int?) {
        val count = rendererCrashCount.incrementAndGet()
        val reason = if (didCrash) "crash" else "os_killed"
        lastEventTimestamp.set(System.currentTimeMillis())
        lastErrorSummary = "renderer_$reason tab=${tabId.take(8)} prio=$priorityAtExit total=$count"
        Log.e(TAG, "WebView renderer gone: $lastErrorSummary")
    }

    fun recordMemoryTrim(level: Int) {
        val count = memoryTrimCount.incrementAndGet()
        lastTrimLevel.set(level)
        lastEventTimestamp.set(System.currentTimeMillis())
        Log.w(TAG, "System memory trim received: level=$level totalTrims=$count")
    }

    fun recordWebViewInitError(error: Throwable) {
        val count = webViewInitErrorCount.incrementAndGet()
        lastEventTimestamp.set(System.currentTimeMillis())
        lastErrorSummary = "webview_init: ${error::class.java.simpleName}: ${error.message.orEmpty().take(80)}"
        Log.e(TAG, "WebView initialization issue (#$count): $lastErrorSummary", error)
    }

    fun snapshot(context: Context, liveWebViews: Int): DiagnosticSnapshot {
        return DiagnosticSnapshot(
            rendererCrashes = rendererCrashCount.get(),
            memoryTrims = memoryTrimCount.get(),
            lastTrimLevel = lastTrimLevel.get(),
            webViewInitErrors = webViewInitErrorCount.get(),
            liveWebViews = liveWebViews,
            isEmulator = isLikelyEmulator(),
            isLowRam = isLowRamDevice(context),
            multiProfileSupported = ProfileManager.isMultiProfileSupported(),
            lastError = lastErrorSummary
        )
    }

    data class DiagnosticSnapshot(
        val rendererCrashes: Int,
        val memoryTrims: Int,
        val lastTrimLevel: Int,
        val webViewInitErrors: Int,
        val liveWebViews: Int,
        val isEmulator: Boolean,
        val isLowRam: Boolean,
        val multiProfileSupported: Boolean,
        val lastError: String
    )
}
