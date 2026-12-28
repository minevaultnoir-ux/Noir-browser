package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val iconKey: String = "web",
    val sortOrder: Int = 0
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val url: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val folder: String = ""
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val domain: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val downloadId: Long = -1L,
    val mimeType: String = "",
    val status: String = STATUS_RUNNING,
    val createdAt: Long = System.currentTimeMillis(),
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val localPath: String = "",
    val errorMessage: String = "",
    val supportsResume: Boolean = false,
    val etag: String = "",
    val spaceId: String = DEFAULT_SPACE_ID
) {
    companion object {
        const val DEFAULT_SPACE_ID = "default"
        const val STATUS_PENDING = "pending"
        const val STATUS_RUNNING = "running"
        const val STATUS_PAUSED = "paused"
        const val STATUS_SUCCESS = "success"
        const val STATUS_FAILED = "failed"
        const val STATUS_CANCELLED = "cancelled"
    }
}

@Entity(tableName = "project_spaces")
data class ProjectSpaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long = 0xFF007AFF,
    val profileName: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tab_groups")
data class TabGroupEntity(
    @PrimaryKey val id: String,
    val spaceId: String = DownloadEntity.DEFAULT_SPACE_ID,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_tabs")
data class SavedTabEntity(
    @PrimaryKey val id: String,
    val spaceId: String = DownloadEntity.DEFAULT_SPACE_ID,
    val url: String,
    val title: String,
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val scrollY: Int = 0,
    val sortOrder: Int = 0,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val statePath: String = "",
    val groupName: String = ""
)

@Entity(tableName = "closed_tabs")
data class ClosedTabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spaceId: String = DownloadEntity.DEFAULT_SPACE_ID,
    val url: String,
    val title: String,
    val closedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_pages")
data class OfflinePageEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val filePath: String,
    val sizeBytes: Long = 0L,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_settings")
data class SiteSettingEntity(
    @PrimaryKey val host: String,
    val desktopSite: Boolean? = null,
    val adBlockEnabled: Boolean? = null,
    val cameraAllowed: Boolean? = null,
    val micAllowed: Boolean? = null,
    val locationAllowed: Boolean? = null,
    val textZoom: Int? = null,
    val hiddenSelectors: String = ""
)

@Entity(tableName = "saved_passwords")
data class SavedPasswordEntity(
    @PrimaryKey val id: String,
    val host: String,
    val username: String,
    val encryptedPassword: String,
    val iv: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "usage_daily")
data class UsageDailyEntity(
    @PrimaryKey val dayKey: String,
    val bytesUsed: Long = 0L,
    val adsBlocked: Long = 0L
)
