package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserPrefs(
    val nightMode: Boolean = false,
    val nightDimIntensity: Float = 0.24f,
    val globalAdBlockEnabled: Boolean = true,
    val orbOnRight: Boolean = true,
    val orbYFraction: Float = 0.72f,
    val hasSeenGuide: Boolean = false
)

class BrowserPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<UserPrefs> = _state.asStateFlow()

    private fun readState(): UserPrefs = UserPrefs(
        nightMode = prefs.getBoolean(KEY_NIGHT_MODE, false),
        nightDimIntensity = prefs.getFloat(KEY_NIGHT_DIM, 0.24f).coerceIn(0.08f, 0.45f),
        globalAdBlockEnabled = prefs.getBoolean(KEY_AD_BLOCK, true),
        orbOnRight = prefs.getBoolean(KEY_ORB_RIGHT, true),
        orbYFraction = prefs.getFloat(KEY_ORB_Y, 0.72f).coerceIn(0.14f, 0.86f),
        hasSeenGuide = prefs.getBoolean(KEY_SEEN_GUIDE, false)
    )

    fun setNightMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NIGHT_MODE, enabled).apply()
        _state.value = _state.value.copy(nightMode = enabled)
    }

    fun setNightDimIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.08f, 0.45f)
        prefs.edit().putFloat(KEY_NIGHT_DIM, clamped).apply()
        _state.value = _state.value.copy(nightDimIntensity = clamped)
    }

    fun setGlobalAdBlock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AD_BLOCK, enabled).apply()
        _state.value = _state.value.copy(globalAdBlockEnabled = enabled)
    }

    fun setOrbPosition(onRight: Boolean, yFraction: Float) {
        val clamped = yFraction.coerceIn(0.14f, 0.86f)
        prefs.edit()
            .putBoolean(KEY_ORB_RIGHT, onRight)
            .putFloat(KEY_ORB_Y, clamped)
            .apply()
        _state.value = _state.value.copy(orbOnRight = onRight, orbYFraction = clamped)
    }

    fun markGuideSeen(seen: Boolean = true) {
        prefs.edit().putBoolean(KEY_SEEN_GUIDE, seen).apply()
        _state.value = _state.value.copy(hasSeenGuide = seen)
    }

    fun applyRestored(
        nightMode: Boolean?,
        globalAdBlockEnabled: Boolean?,
        orbOnRight: Boolean?,
        orbYFraction: Float?
    ) {
        val editor = prefs.edit()
        nightMode?.let { editor.putBoolean(KEY_NIGHT_MODE, it) }
        globalAdBlockEnabled?.let { editor.putBoolean(KEY_AD_BLOCK, it) }
        orbOnRight?.let { editor.putBoolean(KEY_ORB_RIGHT, it) }
        orbYFraction?.let { editor.putFloat(KEY_ORB_Y, it.coerceIn(0.14f, 0.86f)) }
        editor.apply()
        _state.value = readState()
    }

    companion object {
        private const val PREFS_NAME = "nocturne_prefs"
        private const val KEY_NIGHT_MODE = "night_mode"
        private const val KEY_NIGHT_DIM = "night_dim_intensity"
        private const val KEY_AD_BLOCK = "global_ad_block"
        private const val KEY_ORB_RIGHT = "orb_on_right"
        private const val KEY_ORB_Y = "orb_y_fraction"
        private const val KEY_SEEN_GUIDE = "has_seen_guide"
    }
}
