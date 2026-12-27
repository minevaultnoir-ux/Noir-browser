package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SearchEngine(val key: String, val label: String, val queryUrl: String) {
    GOOGLE("google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BING("bing", "Bing", "https://www.bing.com/search?q=");

    companion object {
        fun fromKey(key: String?): SearchEngine =
            entries.firstOrNull { it.key == key } ?: GOOGLE
    }
}

data class BrowserPrefs(
    val language: String = BrowserPreferences.DEFAULT_LANGUAGE,
    val desktopSite: Boolean = false,
    val nightMode: Boolean = false,
    val adBlockEnabled: Boolean = true,
    val dataSaverEnabled: Boolean = false,
    val appLockEnabled: Boolean = false,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE
)

class BrowserPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<BrowserPrefs> = _state.asStateFlow()

    private fun read(): BrowserPrefs = BrowserPrefs(
        language = if (prefs.getString(KEY_LANG, DEFAULT_LANGUAGE) == "bn") "bn" else DEFAULT_LANGUAGE,
        desktopSite = prefs.getBoolean(KEY_DESKTOP, false),
        nightMode = prefs.getBoolean(KEY_NIGHT, false),
        adBlockEnabled = prefs.getBoolean(KEY_AD_BLOCK, true),
        dataSaverEnabled = prefs.getBoolean(KEY_DATA_SAVER, false),
        appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false),
        searchEngine = SearchEngine.fromKey(prefs.getString(KEY_SEARCH_ENGINE, "google"))
    )

    fun setLanguage(lang: String) {
        val code = if (lang == "bn") "bn" else DEFAULT_LANGUAGE
        prefs.edit().putString(KEY_LANG, code).apply()
        _state.value = _state.value.copy(language = code)
    }

    fun setDesktopSite(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP, enabled).apply()
        _state.value = _state.value.copy(desktopSite = enabled)
    }

    fun setNightMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NIGHT, enabled).apply()
        _state.value = _state.value.copy(nightMode = enabled)
    }

    fun setAdBlock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AD_BLOCK, enabled).apply()
        _state.value = _state.value.copy(adBlockEnabled = enabled)
    }

    fun setDataSaver(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
        _state.value = _state.value.copy(dataSaverEnabled = enabled)
    }

    fun setAppLock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _state.value = _state.value.copy(appLockEnabled = enabled)
    }

    fun setSearchEngine(engine: SearchEngine) {
        prefs.edit().putString(KEY_SEARCH_ENGINE, engine.key).apply()
        _state.value = _state.value.copy(searchEngine = engine)
    }

    companion object {
        const val DEFAULT_LANGUAGE = "en"
        private const val PREFS_NAME = "poth_browser_prefs"
        private const val KEY_LANG = "language"
        private const val KEY_DESKTOP = "desktop_site"
        private const val KEY_NIGHT = "night_mode"
        private const val KEY_AD_BLOCK = "ad_block"
        private const val KEY_DATA_SAVER = "data_saver"
        private const val KEY_APP_LOCK = "app_lock"
        private const val KEY_SEARCH_ENGINE = "search_engine"
    }
}
