package com.example.core

import androidx.compose.runtime.Immutable

enum class ThemeMode(val key: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromKey(value: String?): ThemeMode = when (value) {
            DARK.key -> DARK
            SYSTEM.key -> SYSTEM
            else -> LIGHT
        }
    }
}

enum class SearchProvider(
    val key: String,
    val label: String,
    val searchUrlPrefix: String
) {
    GOOGLE("google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BING("bing", "Bing", "https://www.bing.com/search?q="),
    BRAVE("brave", "Brave", "https://search.brave.com/search?q=");

    companion object {
        fun fromKey(value: String?): SearchProvider =
            entries.firstOrNull { it.key == value } ?: GOOGLE
    }
}

enum class AutoClosePolicy(val key: String, val durationMs: Long?) {
    MANUAL("manual", null),
    ONE_DAY("1d", 24L * 60L * 60L * 1000L),
    ONE_WEEK("1w", 7L * 24L * 60L * 60L * 1000L),
    ONE_MONTH("1m", 30L * 24L * 60L * 60L * 1000L);

    companion object {
        fun fromKey(value: String?): AutoClosePolicy =
            entries.firstOrNull { it.key == value } ?: MANUAL
    }
}

enum class BrowserDestination {
    START_PAGE,
    WEB_VIEW,
    TAB_GRID
}

enum class LibraryTab {
    BOOKMARKS,
    READING_LIST,
    HISTORY
}

enum class ReaderTheme {
    LIGHT,
    SEPIA,
    DARK
}

@Immutable
data class BrowserConfig(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val searchProvider: SearchProvider = SearchProvider.GOOGLE,
    val autoClosePolicy: AutoClosePolicy = AutoClosePolicy.MANUAL,
    val shieldEnabled: Boolean = true,
    val desktopDefault: Boolean = false,
    val textZoom: Int = 100,
    val appLockEnabled: Boolean = false,
    val wallpaperPath: String = "",
    val trackersBlockedTotal: Long = 0L,
    val bytesDownloadedTotal: Long = 0L,
    val activeGroupId: String = DEFAULT_GROUP_ID,
    val activeTabId: String? = null
) {
    companion object {
        const val DEFAULT_GROUP_ID = "default_group"
    }
}

@Immutable
data class TabSnapshot(
    val id: String,
    val groupId: String,
    val url: String = "",
    val title: String = "Start Page",
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val desktopMode: Boolean = false,
    val textZoom: Int = 100,
    val scrollY: Int = 0,
    val errorKind: PageErrorKind? = null,
    val errorMessage: String = "",
    val lastVisitedAt: Long = System.currentTimeMillis()
) {
    val isStartPage: Boolean get() = url.isBlank()
    val domain: String get() = UrlResolver.displayHost(url)
    val isSecure: Boolean get() = UrlResolver.isHttps(url)
}

enum class PageErrorKind {
    OFFLINE,
    LOAD_FAILED,
    CRASHED
}

@Immutable
data class ReaderArticle(
    val title: String,
    val byline: String,
    val paragraphs: List<String>,
    val sourceUrl: String
)

@Immutable
data class FindBarState(
    val visible: Boolean = false,
    val query: String = "",
    val activeMatch: Int = 0,
    val totalMatches: Int = 0
)

@Immutable
data class SearchSuggestion(
    val label: String,
    val subtitle: String,
    val targetUrl: String,
    val kind: SuggestionKind
)

enum class SuggestionKind {
    OPEN_TAB,
    BOOKMARK,
    HISTORY,
    SEARCH
}

@Immutable
data class PermissionRequestUi(
    val host: String,
    val kind: PermissionKind
)

enum class PermissionKind {
    CAMERA,
    MICROPHONE,
    LOCATION
}

@Immutable
data class DownloadItemUi(
    val id: String,
    val url: String,
    val fileName: String,
    val localPath: String,
    val mimeType: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val speedBytesPerSec: Long,
    val status: DownloadStatus,
    val createdAt: Long
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class DownloadStatus(val code: String) {
    RUNNING("running"),
    PAUSED("paused"),
    COMPLETED("completed"),
    FAILED("failed"),
    CANCELED("canceled");

    companion object {
        fun fromCode(code: String): DownloadStatus =
            entries.firstOrNull { it.code == code } ?: FAILED
    }
}

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object PageMenu : ActiveSheet
    data class Library(val initialTab: LibraryTab = LibraryTab.BOOKMARKS) : ActiveSheet
    data object Downloads : ActiveSheet
    data object Settings : ActiveSheet
    data class Reader(val article: ReaderArticle) : ActiveSheet
    data class FavoriteEditor(val existingId: String? = null, val title: String = "", val url: String = "") : ActiveSheet
    data class GroupEditor(val groupId: String? = null, val currentName: String = "") : ActiveSheet
    data class MoveTab(val tabId: String) : ActiveSheet
    data class DeleteGroupConfirm(val groupId: String, val name: String, val tabCount: Int) : ActiveSheet
    data object CloseAllConfirm : ActiveSheet
    data object ClearDataConfirm : ActiveSheet
    data object ExitConfirm : ActiveSheet
    data class SslWarning(val host: String) : ActiveSheet
}
