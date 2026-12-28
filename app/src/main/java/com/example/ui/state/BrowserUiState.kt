package com.example.ui.state

import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SafeBrowsingResponse
import com.example.browser.PageErrorInfo
import com.example.browser.ReaderArticle
import com.example.data.BookmarkEntity
import com.example.data.DownloadEntity
import com.example.data.ProjectSpaceEntity
import com.example.data.ShortcutEntity
import com.example.data.TabGroupEntity

enum class BrowserScreen {
    HOME,
    WEB,
    OPEN_PAGES,
    DOWNLOADS
}

data class BrowserTab(
    val id: String,
    val url: String,
    val title: String,
    val spaceId: String = DownloadEntity.DEFAULT_SPACE_ID,
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val scrollY: Int = 0,
    val sortOrder: Int = 0,
    val groupName: String = "",
    val statePath: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val error: PageErrorInfo? = null,
    val crashed: Boolean = false,
    val lastUsedAt: Long = System.currentTimeMillis()
)

data class SplitScreenState(
    val topTabId: String,
    val bottomTabId: String,
    val splitRatio: Float = 0.5f,
    val activePaneIsTop: Boolean = true
)

data class ExternalAppPrompt(
    val tabId: String,
    val scheme: String,
    val rawUri: String,
    val sourceDomain: String
)

data class SafeBrowsingPrompt(
    val tabId: String,
    val url: String,
    val threatType: Int,
    val response: SafeBrowsingResponse?
)

data class SitePermissionPrompt(
    val tabId: String,
    val host: String,
    val wantsCamera: Boolean,
    val wantsMic: Boolean,
    val resources: Array<String>,
    val request: PermissionRequest
)

data class LocationPermissionPrompt(
    val tabId: String,
    val origin: String,
    val host: String,
    val callback: GeolocationPermissions.Callback
)

data class PendingPasswordSave(
    val host: String,
    val username: String,
    val password: String
)

data class FindInPageState(
    val visible: Boolean = false,
    val query: String = "",
    val activeOrdinal: Int = 0,
    val totalMatches: Int = 0
)

data class UndoCloseBanner(
    val tabTitle: String,
    val url: String,
    val spaceId: String
)

sealed class BrowserSheet {
    data object None : BrowserSheet()
    data object MoreMenu : BrowserSheet()
    data object SavedPages : BrowserSheet()
    data object History : BrowserSheet()
    data object Downloads : BrowserSheet()
    data object Settings : BrowserSheet()
    data object Spaces : BrowserSheet()
    data object OfflinePages : BrowserSheet()
    data object ClosedTabs : BrowserSheet()
    data object SitePermissions : BrowserSheet()
    data object UsageStats : BrowserSheet()
    data object Passwords : BrowserSheet()
    data object TabGroups : BrowserSheet()
    data class ReaderMode(val article: ReaderArticle, val url: String) : BrowserSheet()
    data class QrShare(val url: String, val title: String) : BrowserSheet()
    data class EditAddress(val initialUrl: String) : BrowserSheet()
    data class ShortcutEditor(val existing: ShortcutEntity? = null) : BrowserSheet()
    data class SpaceEditor(val existing: ProjectSpaceEntity? = null) : BrowserSheet()
    data class ConfirmDeleteSpace(val space: ProjectSpaceEntity) : BrowserSheet()
    data class ConfirmDeleteGroup(val group: TabGroupEntity) : BrowserSheet()
    data class MoveTabToGroup(val tab: BrowserTab) : BrowserSheet()
    data class LinkActions(val url: String) : BrowserSheet()
    data class BookmarkEditor(val bookmark: BookmarkEntity) : BrowserSheet()
    data class RenameDownload(val item: DownloadEntity) : BrowserSheet()
    data object TextZoom : BrowserSheet()
    data object ConfirmCloseAllTabs : BrowserSheet()
    data object ConfirmClearData : BrowserSheet()
    data object ConfirmExit : BrowserSheet()
}
