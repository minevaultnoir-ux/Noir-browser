package com.example.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

class VelaRepository(
    private val dao: VelaDao,
    val settings: VelaSettings
) {
    val config: StateFlow<BrowserConfig> = settings.config
    val favorites: Flow<List<FavoriteRecord>> = dao.observeFavorites()
    val bookmarks: Flow<List<BookmarkRecord>> = dao.observeBookmarks()
    val readingList: Flow<List<ReadingRecord>> = dao.observeReadingList()
    val history: Flow<List<HistoryRecord>> = dao.observeHistory()
    val groups: Flow<List<TabGroupRecord>> = dao.observeGroups()
    val hostPolicies: Flow<List<HostPolicyRecord>> = dao.observeHostPolicies()
    val downloads: Flow<List<DownloadRecord>> = dao.observeDownloads()

    suspend fun ensureDefaults() {
        if (dao.countGroups() == 0) {
            dao.upsertGroup(
                TabGroupRecord(
                    id = BrowserConfig.DEFAULT_GROUP_ID,
                    name = "Start",
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        if (dao.countFavorites() == 0) {
            val seeds = listOf(
                FavoriteRecord("fav_apple", "Apple", "https://www.apple.com", 0xFF1C1C1EL, 0),
                FavoriteRecord("fav_google", "Google", "https://www.google.com", 0xFF007AFFL, 1),
                FavoriteRecord("fav_wiki", "Wikipedia", "https://www.wikipedia.org", 0xFF5856D6L, 2),
                FavoriteRecord("fav_yt", "YouTube", "https://m.youtube.com", 0xFFFF3B30L, 3),
                FavoriteRecord("fav_github", "GitHub", "https://github.com", 0xFF34C759L, 4),
                FavoriteRecord("fav_reddit", "Reddit", "https://www.reddit.com", 0xFFFF9500L, 5),
                FavoriteRecord("fav_news", "BBC News", "https://www.bbc.com/news", 0xFFAF52DEL, 6),
                FavoriteRecord("fav_weather", "Weather", "https://weather.com", 0xFF32ADE6L, 7)
            )
            seeds.forEach { dao.upsertFavorite(it) }
        }
    }

    suspend fun loadSavedTabs(): List<SavedTabRecord> = dao.getAllSavedTabs()

    suspend fun saveTab(tab: TabSnapshot) {
        if (tab.isPrivate) return
        dao.upsertTab(
            SavedTabRecord(
                id = tab.id,
                groupId = tab.groupId,
                url = tab.url,
                title = tab.title,
                isPinned = tab.isPinned,
                desktopMode = tab.desktopMode,
                textZoom = tab.textZoom,
                scrollY = tab.scrollY,
                lastVisitedAt = tab.lastVisitedAt
            )
        )
    }

    suspend fun removeTab(tabId: String) = dao.deleteTab(tabId)

    suspend fun createGroup(name: String): TabGroupRecord {
        val clean = name.trim().ifBlank { "Group" }
        val group = TabGroupRecord(
            id = "grp_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertGroup(group)
        return group
    }

    suspend fun renameGroup(groupId: String, name: String, createdAt: Long) {
        dao.upsertGroup(TabGroupRecord(groupId, name.trim().ifBlank { "Group" }, createdAt))
    }

    suspend fun deleteGroup(groupId: String) {
        dao.deleteTabsInGroup(groupId)
        dao.deleteGroup(groupId)
    }

    suspend fun saveFavorite(existingId: String?, title: String, url: String, position: Int) {
        val cleanUrl = UrlResolver.resolveInput(url, config.value.searchProvider)
        if (cleanUrl.isBlank()) return
        val id = existingId ?: "fav_${UUID.randomUUID().toString().take(8)}"
        val palette = listOf(0xFF007AFFL, 0xFF5856D6L, 0xFF34C759L, 0xFFFF9500L, 0xFFAF52DEL, 0xFFFF3B30L)
        val color = palette[kotlin.math.abs(cleanUrl.hashCode()) % palette.size]
        dao.upsertFavorite(
            FavoriteRecord(
                id = id,
                title = title.trim().ifBlank { UrlResolver.displayHost(cleanUrl) },
                url = cleanUrl,
                accentColor = color,
                position = position
            )
        )
    }

    suspend fun deleteFavorite(id: String) = dao.deleteFavorite(id)

    suspend fun saveBookmark(url: String, title: String, folder: String = "Bookmarks") {
        if (!UrlResolver.isSafeWebUrl(url)) return
        dao.upsertBookmark(
            BookmarkRecord(
                url = url,
                title = title.trim().ifBlank { UrlResolver.displayHost(url) },
                folder = folder.trim().ifBlank { "Bookmarks" },
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBookmark(url: String) = dao.deleteBookmark(url)

    suspend fun saveReadingItem(url: String, title: String, excerpt: String = "") {
        if (!UrlResolver.isSafeWebUrl(url)) return
        dao.upsertReading(
            ReadingRecord(
                url = url,
                title = title.trim().ifBlank { UrlResolver.displayHost(url) },
                excerpt = excerpt.trim().take(220),
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteReadingItem(url: String) = dao.deleteReading(url)

    suspend fun recordHistory(url: String, title: String) {
        if (!UrlResolver.isSafeWebUrl(url)) return
        dao.insertHistory(
            HistoryRecord(
                url = url,
                title = title.trim().ifBlank { UrlResolver.displayHost(url) },
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = dao.deleteHistoryItem(id)
    suspend fun clearHistory() = dao.clearHistory()

    suspend fun saveHostPolicy(policy: HostPolicyRecord) = dao.upsertHostPolicy(policy)
    suspend fun upsertDownload(record: DownloadRecord) = dao.upsertDownload(record)
    suspend fun deleteDownload(id: String) = dao.deleteDownload(id)
}
