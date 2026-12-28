package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrowserRepository(
    private val db: BrowserDatabase,
    private val preferences: BrowserPreferences
) {
    val shortcuts: Flow<List<ShortcutEntity>> = db.shortcutDao().observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val spaces: Flow<List<ProjectSpaceEntity>> = db.spaceDao().observeAll()
    val tabGroups: Flow<List<TabGroupEntity>> = db.tabGroupDao().observeAll()
    val closedTabs: Flow<List<ClosedTabEntity>> = db.closedTabDao().observeRecent()
    val offlinePages: Flow<List<OfflinePageEntity>> = db.offlinePageDao().observeAll()
    val siteSettings: Flow<List<SiteSettingEntity>> = db.siteSettingDao().observeAll()
    val savedPasswords: Flow<List<SavedPasswordEntity>> = db.savedPasswordDao().observeAll()
    val usageDaily: Flow<List<UsageDailyEntity>> = db.usageDao().observeRecent()
    val prefs: StateFlow<BrowserPrefs> = preferences.state

    suspend fun ensureDefaults() {
        if (db.shortcutDao().count() == 0) {
            db.shortcutDao().upsertAll(defaultShortcuts())
        }
        val existingSpaces = db.spaceDao().getAllOnce()
        if (existingSpaces.none { it.id == DownloadEntity.DEFAULT_SPACE_ID }) {
            db.spaceDao().upsert(
                ProjectSpaceEntity(
                    id = DownloadEntity.DEFAULT_SPACE_ID,
                    name = "Main",
                    colorHex = 0xFF007AFF,
                    profileName = "Default",
                    note = "",
                    createdAt = 0L
                )
            )
        }
    }

    suspend fun ensureDefaultShortcuts() = ensureDefaults()

    // Shortcuts
    suspend fun upsertShortcut(shortcut: ShortcutEntity) = db.shortcutDao().upsert(shortcut)
    suspend fun upsertShortcuts(list: List<ShortcutEntity>) = db.shortcutDao().upsertAll(list)
    suspend fun deleteShortcut(id: String) = db.shortcutDao().deleteById(id)

    // Bookmarks with folders
    suspend fun saveBookmark(url: String, title: String, folder: String = "") {
        if (!UrlUtils.isSafeHttpUrl(url)) return
        db.bookmarkDao().upsert(
            BookmarkEntity(
                url = url,
                title = title.ifBlank { UrlUtils.displayDomain(url) },
                createdAt = System.currentTimeMillis(),
                folder = folder.trim()
            )
        )
    }

    suspend fun updateBookmarkFolder(url: String, folder: String) =
        db.bookmarkDao().updateFolder(url, folder.trim())

    suspend fun deleteBookmark(url: String) = db.bookmarkDao().deleteByUrl(url)

    // History
    suspend fun addHistory(url: String, title: String) {
        if (!UrlUtils.isSafeHttpUrl(url)) return
        val domain = UrlUtils.displayDomain(url)
        db.historyDao().insert(
            HistoryEntity(
                url = url,
                title = title.ifBlank { domain },
                domain = domain,
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)
    suspend fun clearHistory() = db.historyDao().clearAll()

    // Spaces
    suspend fun getSpacesOnce(): List<ProjectSpaceEntity> = db.spaceDao().getAllOnce()
    suspend fun upsertSpace(space: ProjectSpaceEntity) = db.spaceDao().upsert(space)
    suspend fun deleteSpace(id: String) {
        db.savedTabDao().deleteBySpace(id)
        db.tabGroupDao().deleteBySpace(id)
        db.spaceDao().deleteById(id)
    }

    // Tab groups
    suspend fun upsertTabGroup(group: TabGroupEntity) = db.tabGroupDao().upsert(group)
    suspend fun renameTabGroup(id: String, newName: String) = db.tabGroupDao().rename(id, newName.trim())
    suspend fun deleteTabGroup(id: String) = db.tabGroupDao().deleteById(id)

    // Persistent tabs
    suspend fun getSavedTabsOnce(): List<SavedTabEntity> = db.savedTabDao().getAllOnce()
    suspend fun replaceNormalSavedTabs(tabs: List<SavedTabEntity>) {
        db.savedTabDao().deleteAllNormal()
        if (tabs.isNotEmpty()) db.savedTabDao().upsertAll(tabs)
    }

    suspend fun deleteSavedTab(id: String) = db.savedTabDao().deleteById(id)

    // Closed tabs (last 20, non-private only)
    suspend fun recordClosedTab(spaceId: String, url: String, title: String) {
        if (!UrlUtils.isSafeHttpUrl(url)) return
        db.closedTabDao().insert(
            ClosedTabEntity(
                spaceId = spaceId,
                url = url,
                title = title.ifBlank { UrlUtils.displayDomain(url) },
                closedAt = System.currentTimeMillis()
            )
        )
        db.closedTabDao().trimTo20()
    }

    suspend fun deleteClosedTab(id: Long) = db.closedTabDao().deleteById(id)
    suspend fun clearClosedTabs() = db.closedTabDao().clearAll()

    // Offline pages
    suspend fun upsertOfflinePage(page: OfflinePageEntity) = db.offlinePageDao().upsert(page)
    suspend fun deleteOfflinePage(id: String) = db.offlinePageDao().deleteById(id)

    // Site settings & permissions
    suspend fun getSiteSetting(host: String): SiteSettingEntity? =
        db.siteSettingDao().getByHost(host.lowercase(Locale.US))

    suspend fun upsertSiteSetting(setting: SiteSettingEntity) =
        db.siteSettingDao().upsert(setting.copy(host = setting.host.lowercase(Locale.US)))

    suspend fun deleteSiteSetting(host: String) =
        db.siteSettingDao().deleteByHost(host.lowercase(Locale.US))

    // Saved passwords (encrypted via Android Keystore)
    suspend fun getPasswordsForHost(host: String): List<SavedPasswordEntity> =
        db.savedPasswordDao().getByHost(host.lowercase(Locale.US))

    suspend fun savePassword(entry: SavedPasswordEntity) =
        db.savedPasswordDao().upsert(entry.copy(host = entry.host.lowercase(Locale.US)))

    suspend fun deletePassword(id: String) = db.savedPasswordDao().deleteById(id)
    suspend fun clearPasswords() = db.savedPasswordDao().clearAll()

    // Usage stats
    suspend fun addUsage(bytesDelta: Long = 0L, adsDelta: Long = 0L) {
        if (bytesDelta <= 0L && adsDelta <= 0L) return
        val key = todayKey()
        val current = db.usageDao().getByDay(key) ?: UsageDailyEntity(key)
        db.usageDao().upsert(
            current.copy(
                bytesUsed = (current.bytesUsed + bytesDelta).coerceAtLeast(0L),
                adsBlocked = (current.adsBlocked + adsDelta).coerceAtLeast(0L)
            )
        )
    }

    // Downloads
    suspend fun recordDownload(
        fileName: String,
        url: String,
        downloadId: Long,
        mimeType: String,
        status: String = DownloadEntity.STATUS_RUNNING,
        totalBytes: Long = -1L,
        downloadedBytes: Long = 0L,
        localPath: String = "",
        spaceId: String = DownloadEntity.DEFAULT_SPACE_ID
    ): Long {
        return db.downloadDao().insert(
            DownloadEntity(
                fileName = fileName,
                url = url,
                downloadId = downloadId,
                mimeType = mimeType,
                status = status,
                createdAt = System.currentTimeMillis(),
                totalBytes = totalBytes,
                downloadedBytes = downloadedBytes,
                localPath = localPath,
                spaceId = spaceId
            )
        )
    }

    suspend fun findDownloadById(id: Long): DownloadEntity? = db.downloadDao().findById(id)

    suspend fun updateDownloadProgress(
        id: Long,
        status: String,
        downloadedBytes: Long,
        totalBytes: Long,
        speedBytesPerSec: Long,
        localPath: String,
        errorMessage: String,
        supportsResume: Boolean,
        etag: String
    ) {
        db.downloadDao().updateProgress(
            id = id,
            status = status,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            speedBytesPerSec = speedBytesPerSec,
            localPath = localPath,
            errorMessage = errorMessage,
            supportsResume = supportsResume,
            etag = etag
        )
    }

    suspend fun renameDownload(id: Long, newName: String, newPath: String) {
        db.downloadDao().updateFileName(id, newName, newPath)
    }

    suspend fun updateDownloadStatus(downloadId: Long, status: String) {
        db.downloadDao().updateStatusByDownloadId(downloadId, status)
    }

    suspend fun findDownloadBySystemId(downloadId: Long): DownloadEntity? =
        db.downloadDao().findByDownloadId(downloadId)

    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteById(id)
    suspend fun clearDownloads() = db.downloadDao().clearAll()

    // Preferences
    fun setLanguage(lang: String) = preferences.setLanguage(lang)
    fun setDesktopSite(enabled: Boolean) = preferences.setDesktopSite(enabled)
    fun setAppearanceMode(mode: String) = preferences.setAppearanceMode(mode)
    fun setNightMode(enabled: Boolean) = preferences.setNightMode(enabled)
    fun setAdBlock(enabled: Boolean) = preferences.setAdBlock(enabled)
    fun setAppLock(enabled: Boolean) = preferences.setAppLock(enabled)
    fun setPrivateLock(enabled: Boolean) = preferences.setPrivateLock(enabled)
    fun setAutoCloseTabsMode(mode: String) = preferences.setAutoCloseTabsMode(mode)
    fun setTextZoom(zoom: Int) = preferences.setTextZoom(zoom)
    fun setActiveSpaceId(spaceId: String) = preferences.setActiveSpaceId(spaceId)
    fun saveSessionPointers(activeTabId: String?, lastScreen: String) =
        preferences.saveSessionPointers(activeTabId, lastScreen)

    fun setSearchDraft(draft: String) = preferences.setSearchDraft(draft)
    fun setWallpaperPath(path: String) = preferences.setWallpaperPath(path)
    fun setAdBlockUpdatedAt(timestamp: Long) = preferences.setAdBlockUpdatedAt(timestamp)

    private fun defaultShortcuts(): List<ShortcutEntity> = listOf(
        ShortcutEntity("google", "Google", "https://www.google.com", "google", 0),
        ShortcutEntity("youtube", "YouTube", "https://m.youtube.com", "youtube", 1),
        ShortcutEntity("facebook", "Facebook", "https://m.facebook.com", "facebook", 2),
        ShortcutEntity("news", "News", "https://www.bbc.com/bengali", "news", 3),
        ShortcutEntity("cricket", "Cricket", "https://www.espncricinfo.com", "cricket", 4)
    )

    companion object {
        fun todayKey(nowMs: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }
}
