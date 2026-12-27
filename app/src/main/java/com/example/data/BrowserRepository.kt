package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class BrowserRepository(
    private val db: BrowserDatabase,
    private val preferences: BrowserPreferences
) {
    val shortcuts: Flow<List<ShortcutEntity>> = db.shortcutDao().observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val prefs: StateFlow<BrowserPrefs> = preferences.state

    suspend fun ensureDefaultShortcuts() {
        if (db.shortcutDao().count() == 0) {
            db.shortcutDao().upsertAll(defaultShortcuts())
        }
    }

    suspend fun upsertShortcut(shortcut: ShortcutEntity) = db.shortcutDao().upsert(shortcut)
    suspend fun deleteShortcut(id: String) = db.shortcutDao().deleteById(id)

    suspend fun saveBookmark(url: String, title: String) {
        if (!UrlUtils.isSafeHttpUrl(url)) return
        db.bookmarkDao().upsert(
            BookmarkEntity(
                url = url,
                title = title.ifBlank { UrlUtils.displayDomain(url) },
                createdAt = System.currentTimeMillis()
            )
        )
    }
    suspend fun deleteBookmark(url: String) = db.bookmarkDao().deleteByUrl(url)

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

    suspend fun recordDownload(
        fileName: String,
        url: String,
        downloadId: Long,
        mimeType: String,
        status: String = DownloadEntity.STATUS_RUNNING
    ) {
        db.downloadDao().insert(
            DownloadEntity(
                fileName = fileName,
                url = url,
                downloadId = downloadId,
                mimeType = mimeType,
                status = status,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateDownloadStatus(downloadId: Long, status: String) {
        db.downloadDao().updateStatusByDownloadId(downloadId, status)
    }

    suspend fun findDownloadBySystemId(downloadId: Long): DownloadEntity? =
        db.downloadDao().findByDownloadId(downloadId)

    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteById(id)

    suspend fun clearDownloads() = db.downloadDao().clearAll()

    fun setLanguage(lang: String) = preferences.setLanguage(lang)
    fun setDesktopSite(enabled: Boolean) = preferences.setDesktopSite(enabled)
    fun setNightMode(enabled: Boolean) = preferences.setNightMode(enabled)
    fun setAdBlock(enabled: Boolean) = preferences.setAdBlock(enabled)
    fun setDataSaver(enabled: Boolean) = preferences.setDataSaver(enabled)
    fun setAppLock(enabled: Boolean) = preferences.setAppLock(enabled)
    fun setSearchEngine(engine: SearchEngine) = preferences.setSearchEngine(engine)

    private fun defaultShortcuts(): List<ShortcutEntity> = listOf(
        ShortcutEntity("google", "Google", "https://www.google.com", "google", 0),
        ShortcutEntity("youtube", "YouTube", "https://m.youtube.com", "youtube", 1),
        ShortcutEntity("facebook", "Facebook", "https://m.facebook.com", "facebook", 2),
        ShortcutEntity("news", "News", "https://www.bbc.com/bengali", "news", 3),
        ShortcutEntity("cricket", "Cricket", "https://www.espncricinfo.com", "cricket", 4)
    )
}
