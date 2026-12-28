package com.example.core

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight local preferences store for Vela.
 * Defaults explicitly to Light (day) mode on first launch.
 */
class VelaSettings(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<BrowserConfig> = _config.asStateFlow()

    private fun readConfig(): BrowserConfig = BrowserConfig(
        themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME, ThemeMode.LIGHT.key)),
        searchProvider = SearchProvider.fromKey(prefs.getString(KEY_SEARCH, SearchProvider.GOOGLE.key)),
        autoClosePolicy = AutoClosePolicy.fromKey(prefs.getString(KEY_AUTO_CLOSE, AutoClosePolicy.MANUAL.key)),
        shieldEnabled = prefs.getBoolean(KEY_SHIELD, true),
        desktopDefault = prefs.getBoolean(KEY_DESKTOP, false),
        textZoom = prefs.getInt(KEY_ZOOM, 100).coerceIn(75, 150),
        appLockEnabled = prefs.getBoolean(KEY_LOCK, false),
        wallpaperPath = prefs.getString(KEY_WALLPAPER, "").orEmpty(),
        trackersBlockedTotal = prefs.getLong(KEY_BLOCKED_TOTAL, 0L),
        bytesDownloadedTotal = prefs.getLong(KEY_DOWNLOAD_TOTAL, 0L),
        activeGroupId = prefs.getString(KEY_GROUP, BrowserConfig.DEFAULT_GROUP_ID)
            ?.ifBlank { BrowserConfig.DEFAULT_GROUP_ID } ?: BrowserConfig.DEFAULT_GROUP_ID,
        activeTabId = prefs.getString(KEY_TAB, null)?.ifBlank { null }
    )

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.key).apply()
        _config.value = _config.value.copy(themeMode = mode)
    }

    fun toggleDayNight(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun setSearchProvider(provider: SearchProvider) {
        prefs.edit().putString(KEY_SEARCH, provider.key).apply()
        _config.value = _config.value.copy(searchProvider = provider)
    }

    fun setAutoClosePolicy(policy: AutoClosePolicy) {
        prefs.edit().putString(KEY_AUTO_CLOSE, policy.key).apply()
        _config.value = _config.value.copy(autoClosePolicy = policy)
    }

    fun setShieldEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHIELD, enabled).apply()
        _config.value = _config.value.copy(shieldEnabled = enabled)
    }

    fun setDesktopDefault(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP, enabled).apply()
        _config.value = _config.value.copy(desktopDefault = enabled)
    }

    fun setTextZoom(zoom: Int) {
        val clamped = zoom.coerceIn(75, 150)
        prefs.edit().putInt(KEY_ZOOM, clamped).apply()
        _config.value = _config.value.copy(textZoom = clamped)
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK, enabled).apply()
        _config.value = _config.value.copy(appLockEnabled = enabled)
    }

    fun setWallpaperPath(path: String) {
        prefs.edit().putString(KEY_WALLPAPER, path).apply()
        _config.value = _config.value.copy(wallpaperPath = path)
    }

    fun incrementBlockedTrackers(delta: Long = 1L) {
        val next = _config.value.trackersBlockedTotal + delta
        prefs.edit().putLong(KEY_BLOCKED_TOTAL, next).apply()
        _config.value = _config.value.copy(trackersBlockedTotal = next)
    }

    fun addDownloadedBytes(delta: Long) {
        if (delta <= 0L) return
        val next = _config.value.bytesDownloadedTotal + delta
        prefs.edit().putLong(KEY_DOWNLOAD_TOTAL, next).apply()
        _config.value = _config.value.copy(bytesDownloadedTotal = next)
    }

    fun setActivePointers(groupId: String, tabId: String?) {
        val safeGroup = groupId.ifBlank { BrowserConfig.DEFAULT_GROUP_ID }
        prefs.edit()
            .putString(KEY_GROUP, safeGroup)
            .putString(KEY_TAB, tabId.orEmpty())
            .apply()
        _config.value = _config.value.copy(activeGroupId = safeGroup, activeTabId = tabId)
    }

    companion object {
        private const val FILE_NAME = "vela_browser_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_SEARCH = "search_provider"
        private const val KEY_AUTO_CLOSE = "auto_close_policy"
        private const val KEY_SHIELD = "shield_enabled"
        private const val KEY_DESKTOP = "desktop_default"
        private const val KEY_ZOOM = "text_zoom"
        private const val KEY_LOCK = "app_lock"
        private const val KEY_WALLPAPER = "wallpaper_path"
        private const val KEY_BLOCKED_TOTAL = "blocked_total"
        private const val KEY_DOWNLOAD_TOTAL = "download_total"
        private const val KEY_GROUP = "active_group_id"
        private const val KEY_TAB = "active_tab_id"
    }
}
