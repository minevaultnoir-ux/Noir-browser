package com.example.design

import android.app.ActivityManager
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * Runtime device capability flags driving animation fallbacks:
 * - [reduceMotion]: honors system Animator Duration Scale == 0
 * - [lowEndDevice]: enables lighter glass shadows and skips costly layers on constrained hardware
 */
@Immutable
data class VelaCapabilities(
    val reduceMotion: Boolean = false,
    val lowEndDevice: Boolean = false
)

val LocalVelaCapabilities = staticCompositionLocalOf { VelaCapabilities() }

@Composable
fun rememberVelaCapabilities(): VelaCapabilities {
    val context = LocalContext.current
    val lowEnd = remember(context) { detectLowEndDevice(context) }
    var reduceMotion by remember(context) { mutableStateOf(readReduceMotion(context)) }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = runCatching {
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        }.getOrNull()

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduceMotion = readReduceMotion(context)
            }
        }

        if (uri != null) {
            runCatching { resolver.registerContentObserver(uri, false, observer) }
        }
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    return remember(reduceMotion, lowEnd) {
        VelaCapabilities(reduceMotion = reduceMotion, lowEndDevice = lowEnd)
    }
}

private fun readReduceMotion(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    scale <= 0f
}.getOrDefault(false)

private fun detectLowEndDevice(context: Context): Boolean = runCatching {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val isLowRam = am?.isLowRamDevice == true
    val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
    isLowRam || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || maxHeapMb in 1L..192L
}.getOrDefault(false)
