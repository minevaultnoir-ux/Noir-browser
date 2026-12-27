package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val purpose: String = "",
    val isKept: Boolean = false,
    val isBookmarked: Boolean = false,
    val groupId: String? = null,
    val canvasX: Float = 0.08f,
    val canvasY: Float = 0.14f,
    val createdAt: Long = System.currentTimeMillis(),
    val lastActiveAt: Long = System.currentTimeMillis(),
    val backgroundSince: Long? = null,
    val sortOrder: Int = 0
)

@Entity(tableName = "card_groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorIndex: Int = 0,
    val canvasX: Float = 0.06f,
    val canvasY: Float = 0.12f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val text: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceCardId: String? = null,
    val canvasX: Float = 0.12f,
    val canvasY: Float = 0.45f,
    val tintIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val domain: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val url: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_settings")
data class SiteSettingEntity(
    @PrimaryKey val host: String,
    val adBlockEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
