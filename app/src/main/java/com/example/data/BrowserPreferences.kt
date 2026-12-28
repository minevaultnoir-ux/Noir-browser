package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SearchEngine(val key: String, val label: String, val queryUrl: String) {
    GOOGLE("google", "Google", "https://www.google.com/search?q=");

    companion object {
        fun fromKey(@Suppress("UNUSED_PARAMETER") key: String?): SearchEngine = GOOGLE
    }
}

data class BrowserPrefs(
    val language: String = BrowserPreferences.DEFAULT_LANGUAGE,
    val desktopSite: Boolean = false,
    val appearanceMode: String = BrowserPreferences.APPEARANCE_LIGHT,
    val adBlockEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val privateLockEnabled: Boolean = false,
    val autoCloseTabsMode: String = BrowserPreferences.AUTO_CLOSE_NEVER,
    val textZoom: Int = 100,
    val activeSpaceId: String = DownloadEntity.DEFAULT_SPACE_ID,
    val activeTabId: String? = null,
    val lastScreen: String = "HOME",
    val lastSearchDraft: String = "",
    val wallpaperPath: String = "",
    val adBlockUpdatedAt: Long = 0L
) {
    val nightMode: Boolean get() = appearanceMode == BrowserPreferences.APPEARANCE_DARK
    val searchEngine: SearchEngine get() = SearchEngine.GOOGLE
}

class BrowserPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<BrowserPrefs> = _state.asStateFlow()

    private fun read(): BrowserPrefs {
        val legacyNight = prefs.getBoolean(KEY_NIGHT, false)
        val storedAppearance = prefs.getString(KEY_APPEARANCE, null)
        val appearance = when (storedAppearance) {
            APPEARANCE_LIGHT, APPEARANCE_DARK, APPEARANCE_SYSTEM -> storedAppearance
            else -> if (legacyNight) APPEARANCE_DARK else APPEARANCE_LIGHT
        }
        val autoClose = when (prefs.getString(KEY_AUTO_CLOSE, AUTO_CLOSE_NEVER)) {
            AUTO_CLOSE_1D, AUTO_CLOSE_1W, AUTO_CLOSE_1M, AUTO_CLOSE_NEVER ->
                prefs.getString(KEY_AUTO_CLOSE, AUTO_CLOSE_NEVER) ?: AUTO_CLOSE_NEVER
            else -> AUTO_CLOSE_NEVER
        }
        return BrowserPrefs(
            language = if (prefs.getString(KEY_LANG, DEFAULT_LANGUAGE) == "bn") "bn" else DEFAULT_LANGUAGE,
            desktopSite = prefs.getBoolean(KEY_DESKTOP, false),
            appearanceMode = appearance,
            adBlockEnabled = prefs.getBoolean(KEY_AD_BLOCK, true),
            appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false),
            privateLockEnabled = prefs.getBoolean(KEY_PRIVATE_LOCK, false),
            autoCloseTabsMode = autoClose,
            textZoom = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(70, 160),
            activeSpaceId = prefs.getString(KEY_ACTIVE_SPACE, DownloadEntity.DEFAULT_SPACE_ID)
                ?.ifBlank { DownloadEntity.DEFAULT_SPACE_ID } ?: DownloadEntity.DEFAULT_SPACE_ID,
            activeTabId = prefs.getString(KEY_ACTIVE_TAB, null)?.ifBlank { null },
            lastScreen = prefs.getString(KEY_LAST_SCREEN, "HOME") ?: "HOME",
            lastSearchDraft = prefs.getString(KEY_SEARCH_DRAFT, "").orEmpty(),
            wallpaperPath = prefs.getString(KEY_WALLPAPER_PATH, "").orEmpty(),
            adBlockUpdatedAt = prefs.getLong(KEY_ADBLOCK_UPDATED, 0L)
        )
    }

    fun setLanguage(lang: String) {
        val code = if (lang == "bn") "bn" else DEFAULT_LANGUAGE
        prefs.edit().putString(KEY_LANG, code).apply()
        _state.value = _state.value.copy(language = code)
    }

    fun setDesktopSite(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP, enabled).apply()
        _state.value = _state.value.copy(desktopSite = enabled)
    }

    fun setAppearanceMode(mode: String) {
        val valid = when (mode) {
            APPEARANCE_LIGHT, APPEARANCE_DARK, APPEARANCE_SYSTEM -> mode
            else -> APPEARANCE_LIGHT
        }
        prefs.edit()
            .putString(KEY_APPEARANCE, valid)
            .putBoolean(KEY_NIGHT, valid == APPEARANCE_DARK)
            .apply()
        _state.value = _state.value.copy(appearanceMode = valid)
    }

    fun setNightMode(enabled: Boolean) =
        setAppearanceMode(if (enabled) APPEARANCE_DARK else APPEARANCE_LIGHT)

    fun setAdBlock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AD_BLOCK, enabled).apply()
        _state.value = _state.value.copy(adBlockEnabled = enabled)
    }

    fun setAppLock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _state.value = _state.value.copy(appLockEnabled = enabled)
    }

    fun setPrivateLock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVATE_LOCK, enabled).apply()
        _state.value = _state.value.copy(privateLockEnabled = enabled)
    }

    fun setAutoCloseTabsMode(mode: String) {
        val valid = when (mode) {
            AUTO_CLOSE_1D, AUTO_CLOSE_1W, AUTO_CLOSE_1M, AUTO_CLOSE_NEVER -> mode
            else -> AUTO_CLOSE_NEVER
        }
        prefs.edit().putString(KEY_AUTO_CLOSE, valid).apply()
        _state.value = _state.value.copy(autoCloseTabsMode = valid)
    }

    fun setTextZoom(zoom: Int) {
        val clamped = zoom.coerceIn(70, 160)
        prefs.edit().putInt(KEY_TEXT_ZOOM, clamped).apply()
        _state.value = _state.value.copy(textZoom = clamped)
    }

    fun setActiveSpaceId(spaceId: String) {
        val clean = spaceId.ifBlank { DownloadEntity.DEFAULT_SPACE_ID }
        prefs.edit().putString(KEY_ACTIVE_SPACE, clean).apply()
        _state.value = _state.value.copy(activeSpaceId = clean)
    }

    fun saveSessionPointers(activeTabId: String?, lastScreen: String) {
        prefs.edit()
            .putString(KEY_ACTIVE_TAB, activeTabId.orEmpty())
            .putString(KEY_LAST_SCREEN, lastScreen)
            .apply()
        _state.value = _state.value.copy(activeTabId = activeTabId, lastScreen = lastScreen)
    }

    fun setSearchDraft(draft: String) {
        val safe = draft.take(512)
        prefs.edit().putString(KEY_SEARCH_DRAFT, safe).apply()
        _state.value = _state.value.copy(lastSearchDraft = safe)
    }

    fun setWallpaperPath(path: String) {
        prefs.edit().putString(KEY_WALLPAPER_PATH, path).apply()
        _state.value = _state.value.copy(wallpaperPath = path)
    }

    fun setAdBlockUpdatedAt(timestamp: Long) {
        prefs.edit().putLong(KEY_ADBLOCK_UPDATED, timestamp).apply()
        _state.value = _state.value.copy(adBlockUpdatedAt = timestamp)
    }

    companion object {
        const val DEFAULT_LANGUAGE = "en"
        const val APPEARANCE_SYSTEM = "system"
        const val APPEARANCE_LIGHT = "light"
        const val APPEARANCE_DARK = "dark"
        const val AUTO_CLOSE_NEVER = "never"
        const val AUTO_CLOSE_1D = "1d"
        const val AUTO_CLOSE_1W = "1w"
        const val AUTO_CLOSE_1M = "1m"

        private const val PREFS_NAME = "poth_browser_prefs"
        private const val KEY_LANG = "language"
        private const val KEY_DESKTOP = "desktop_site"
        private const val KEY_NIGHT = "night_mode"
        private const val KEY_APPEARANCE = "appearance_mode"
        private const val KEY_AD_BLOCK = "ad_block"
        private const val KEY_APP_LOCK = "app_lock"
        private const val KEY_PRIVATE_LOCK = "private_lock"
        private const val KEY_AUTO_CLOSE = "auto_close_tabs"
        private const val KEY_TEXT_ZOOM = "text_zoom"
        private const val KEY_ACTIVE_SPACE = "active_space_id"
        private const val KEY_ACTIVE_TAB = "active_tab_id"
        private const val KEY_LAST_SCREEN = "last_screen"
        private const val KEY_SEARCH_DRAFT = "search_draft"
        private const val KEY_WALLPAPER_PATH = "wallpaper_path"
        private const val KEY_ADBLOCK_UPDATED = "adblock_updated_at"

        fun autoCloseThresholdMs(mode: String): Long? = when (mode) {
            AUTO_CLOSE_1D -> 24L * 60L * 60L * 1000L
            AUTO_CLOSE_1W -> 7L * 24L * 60L * 60L * 1000L
            AUTO_CLOSE_1M -> 30L * 24L * 60L * 60L * 1000L
            else -> null
        }
    }
}
