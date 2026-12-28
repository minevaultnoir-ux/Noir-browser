package com.example.core

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteRecord(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val accentColor: Long,
    val position: Int
)

@Entity(tableName = "bookmarks")
data class BookmarkRecord(
    @PrimaryKey val url: String,
    val title: String,
    val folder: String,
    val createdAt: Long
)

@Entity(tableName = "reading_list")
data class ReadingRecord(
    @PrimaryKey val url: String,
    val title: String,
    val excerpt: String,
    val savedAt: Long
)

@Entity(tableName = "history")
data class HistoryRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val url: String,
    val title: String,
    val visitedAt: Long
)

@Entity(tableName = "tab_groups")
data class TabGroupRecord(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long
)

@Entity(tableName = "saved_tabs")
data class SavedTabRecord(
    @PrimaryKey val id: String,
    val groupId: String,
    val url: String,
    val title: String,
    val isPinned: Boolean,
    val desktopMode: Boolean,
    val textZoom: Int,
    val scrollY: Int,
    val lastVisitedAt: Long
)

@Entity(tableName = "host_policies")
data class HostPolicyRecord(
    @PrimaryKey val host: String,
    val shieldDisabled: Boolean = false,
    val desktopSite: Boolean = false,
    val textZoom: Int = 0
)

@Entity(tableName = "downloads")
data class DownloadRecord(
    @PrimaryKey val id: String,
    val url: String,
    val fileName: String,
    val localPath: String,
    val mimeType: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String,
    val createdAt: Long
)

@Dao
interface VelaDao {
    // Favorites
    @Query("SELECT * FROM favorites ORDER BY position ASC")
    fun observeFavorites(): Flow<List<FavoriteRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(item: FavoriteRecord)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteFavorite(id: String)

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun countFavorites(): Int

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(item: BookmarkRecord)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteBookmark(url: String)

    // Reading list
    @Query("SELECT * FROM reading_list ORDER BY savedAt DESC")
    fun observeReadingList(): Flow<List<ReadingRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReading(item: ReadingRecord)

    @Query("DELETE FROM reading_list WHERE url = :url")
    suspend fun deleteReading(url: String)

    // History
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 500")
    fun observeHistory(): Flow<List<HistoryRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: HistoryRecord)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    // Tab groups
    @Query("SELECT * FROM tab_groups ORDER BY createdAt ASC")
    fun observeGroups(): Flow<List<TabGroupRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: TabGroupRecord)

    @Query("DELETE FROM tab_groups WHERE id = :id")
    suspend fun deleteGroup(id: String)

    @Query("SELECT COUNT(*) FROM tab_groups")
    suspend fun countGroups(): Int

    // Saved tabs
    @Query("SELECT * FROM saved_tabs ORDER BY isPinned DESC, lastVisitedAt DESC")
    suspend fun getAllSavedTabs(): List<SavedTabRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTab(tab: SavedTabRecord)

    @Query("DELETE FROM saved_tabs WHERE id = :id")
    suspend fun deleteTab(id: String)

    @Query("DELETE FROM saved_tabs WHERE groupId = :groupId")
    suspend fun deleteTabsInGroup(groupId: String)

    // Per-host policies
    @Query("SELECT * FROM host_policies")
    fun observeHostPolicies(): Flow<List<HostPolicyRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHostPolicy(policy: HostPolicyRecord)

    // Downloads
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeDownloads(): Flow<List<DownloadRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(item: DownloadRecord)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownload(id: String)
}

@Database(
    entities = [
        FavoriteRecord::class,
        BookmarkRecord::class,
        ReadingRecord::class,
        HistoryRecord::class,
        TabGroupRecord::class,
        SavedTabRecord::class,
        HostPolicyRecord::class,
        DownloadRecord::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VelaDatabase : RoomDatabase() {
    abstract fun dao(): VelaDao

    companion object {
        @Volatile
        private var instance: VelaDatabase? = null

        fun get(context: Context): VelaDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                VelaDatabase::class.java,
                "vela_browser.db"
            ).build().also { instance = it }
        }
    }
}
