package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<ShortcutEntity>>

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: ShortcutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shortcuts: List<ShortcutEntity>)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: BookmarkEntity)

    @Query("UPDATE bookmarks SET folder = :folder WHERE url = :url")
    suspend fun updateFolder(url: String, folder: String)

    @Query("UPDATE bookmarks SET folder = '' WHERE folder = :folder")
    suspend fun clearFolder(folder: String)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 500")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC LIMIT 200")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE downloadId = :downloadId LIMIT 1")
    suspend fun findByDownloadId(downloadId: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DownloadEntity): Long

    @Query(
        "UPDATE downloads SET status = :status, downloadedBytes = :downloadedBytes, " +
            "totalBytes = :totalBytes, speedBytesPerSec = :speedBytesPerSec, " +
            "localPath = :localPath, errorMessage = :errorMessage, " +
            "supportsResume = :supportsResume, etag = :etag WHERE id = :id"
    )
    suspend fun updateProgress(
        id: Long,
        status: String,
        downloadedBytes: Long,
        totalBytes: Long,
        speedBytesPerSec: Long,
        localPath: String,
        errorMessage: String,
        supportsResume: Boolean,
        etag: String
    )

    @Query("UPDATE downloads SET fileName = :fileName, localPath = :localPath WHERE id = :id")
    suspend fun updateFileName(id: Long, fileName: String, localPath: String)

    @Query("UPDATE downloads SET status = :status WHERE downloadId = :downloadId")
    suspend fun updateStatusByDownloadId(downloadId: Long, status: String)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface SpaceDao {
    @Query("SELECT * FROM project_spaces ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ProjectSpaceEntity>>

    @Query("SELECT * FROM project_spaces ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<ProjectSpaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(space: ProjectSpaceEntity)

    @Query("DELETE FROM project_spaces WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TabGroupDao {
    @Query("SELECT * FROM tab_groups ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<TabGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: TabGroupEntity)

    @Query("UPDATE tab_groups SET name = :newName WHERE id = :id")
    suspend fun rename(id: String, newName: String)

    @Query("DELETE FROM tab_groups WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tab_groups WHERE spaceId = :spaceId")
    suspend fun deleteBySpace(spaceId: String)
}

@Dao
interface SavedTabDao {
    @Query("SELECT * FROM saved_tabs ORDER BY isPinned DESC, sortOrder ASC")
    suspend fun getAllOnce(): List<SavedTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tabs: List<SavedTabEntity>)

    @Query("DELETE FROM saved_tabs WHERE isPrivate = 0")
    suspend fun deleteAllNormal()

    @Query("DELETE FROM saved_tabs WHERE spaceId = :spaceId")
    suspend fun deleteBySpace(spaceId: String)

    @Query("DELETE FROM saved_tabs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ClosedTabDao {
    @Query("SELECT * FROM closed_tabs ORDER BY closedAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<ClosedTabEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClosedTabEntity)

    @Query("DELETE FROM closed_tabs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM closed_tabs WHERE id NOT IN (SELECT id FROM closed_tabs ORDER BY closedAt DESC LIMIT 20)")
    suspend fun trimTo20()

    @Query("DELETE FROM closed_tabs")
    suspend fun clearAll()
}

@Dao
interface OfflinePageDao {
    @Query("SELECT * FROM offline_pages ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<OfflinePageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(page: OfflinePageEntity)

    @Query("DELETE FROM offline_pages WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SiteSettingDao {
    @Query("SELECT * FROM site_settings ORDER BY host ASC")
    fun observeAll(): Flow<List<SiteSettingEntity>>

    @Query("SELECT * FROM site_settings WHERE host = :host LIMIT 1")
    suspend fun getByHost(host: String): SiteSettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: SiteSettingEntity)

    @Query("DELETE FROM site_settings WHERE host = :host")
    suspend fun deleteByHost(host: String)
}

@Dao
interface SavedPasswordDao {
    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SavedPasswordEntity>>

    @Query("SELECT * FROM saved_passwords WHERE host = :host ORDER BY updatedAt DESC")
    suspend fun getByHost(host: String): List<SavedPasswordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SavedPasswordEntity)

    @Query("DELETE FROM saved_passwords WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM saved_passwords")
    suspend fun clearAll()
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage_daily ORDER BY dayKey DESC LIMIT 40")
    fun observeRecent(): Flow<List<UsageDailyEntity>>

    @Query("SELECT * FROM usage_daily WHERE dayKey = :dayKey LIMIT 1")
    suspend fun getByDay(dayKey: String): UsageDailyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: UsageDailyEntity)
}
