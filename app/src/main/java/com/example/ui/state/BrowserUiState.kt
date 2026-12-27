package com.example.ui.state

import com.example.browser.PageErrorInfo
import com.example.data.ShortcutEntity

enum class BrowserScreen {
    HOME,
    WEB,
    OPEN_PAGES
}

data class BrowserTab(
    val id: String,
    val url: String,
    val title: String,
    val isPrivate: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val error: PageErrorInfo? = null,
    val crashed: Boolean = false,
    val lastUsedAt: Long = System.currentTimeMillis()
)

data class ExternalAppPrompt(
    val tabId: String,
    val scheme: String,
    val rawUri: String,
    val sourceDomain: String
)

sealed class BrowserSheet {
    data object None : BrowserSheet()
    data object MoreMenu : BrowserSheet()
    data object SavedPages : BrowserSheet()
    data object History : BrowserSheet()
    data object Downloads : BrowserSheet()
    data object Settings : BrowserSheet()
    data class EditAddress(val initialUrl: String) : BrowserSheet()
    data class ShortcutEditor(val existing: ShortcutEntity? = null) : BrowserSheet()
    data object ConfirmClearData : BrowserSheet()
}
