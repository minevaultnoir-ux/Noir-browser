package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class BrowserRepository(
    private val db: BrowserDatabase,
    private val preferences: BrowserPreferences
) {
    val cards: Flow<List<CardEntity>> = db.cardDao().observeAll()
    val groups: Flow<List<GroupEntity>> = db.groupDao().observeAll()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val siteSettings: Flow<List<SiteSettingEntity>> = db.siteSettingDao().observeAll()
    val prefs: StateFlow<UserPrefs> = preferences.state

    suspend fun getAllCards(): List<CardEntity> = db.cardDao().getAll()
    suspend fun getCardById(id: String): CardEntity? = db.cardDao().getById(id)
    suspend fun upsertCard(card: CardEntity) = db.cardDao().upsert(card)
    suspend fun upsertCards(cards: List<CardEntity>) = db.cardDao().upsertAll(cards)
    suspend fun deleteCard(id: String) = db.cardDao().deleteById(id)
    suspend fun clearCards() = db.cardDao().clearAll()

    suspend fun getAllGroups(): List<GroupEntity> = db.groupDao().getAll()
    suspend fun upsertGroup(group: GroupEntity) = db.groupDao().upsert(group)
    suspend fun upsertGroups(groups: List<GroupEntity>) = db.groupDao().upsertAll(groups)
    suspend fun deleteGroup(id: String) = db.groupDao().deleteById(id)
    suspend fun clearGroups() = db.groupDao().clearAll()

    suspend fun getAllNotes(): List<NoteEntity> = db.noteDao().getAll()
    suspend fun upsertNote(note: NoteEntity) = db.noteDao().upsert(note)
    suspend fun upsertNotes(notes: List<NoteEntity>) = db.noteDao().upsertAll(notes)
    suspend fun deleteNote(id: String) = db.noteDao().deleteById(id)
    suspend fun clearNotes() = db.noteDao().clearAll()

    suspend fun getAllHistory(): List<HistoryEntity> = db.historyDao().getAll()
    suspend fun addHistory(url: String, title: String) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) return
        val domain = UrlUtils.extractHost(url) ?: url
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

    suspend fun getAllBookmarks(): List<BookmarkEntity> = db.bookmarkDao().getAll()
    suspend fun upsertBookmark(bookmark: BookmarkEntity) = db.bookmarkDao().upsert(bookmark)
    suspend fun upsertBookmarks(bookmarks: List<BookmarkEntity>) = db.bookmarkDao().upsertAll(bookmarks)
    suspend fun deleteBookmark(url: String) = db.bookmarkDao().deleteByUrl(url)
    suspend fun clearBookmarks() = db.bookmarkDao().clearAll()

    suspend fun getAllSiteSettings(): List<SiteSettingEntity> = db.siteSettingDao().getAll()
    suspend fun setSiteAdBlock(host: String, enabled: Boolean) {
        val clean = host.trim().lowercase()
        if (clean.isEmpty()) return
        db.siteSettingDao().upsert(
            SiteSettingEntity(host = clean, adBlockEnabled = enabled, updatedAt = System.currentTimeMillis())
        )
    }
    suspend fun clearSiteSettings() = db.siteSettingDao().clearAll()

    fun setNightMode(enabled: Boolean) = preferences.setNightMode(enabled)
    fun setNightDimIntensity(intensity: Float) = preferences.setNightDimIntensity(intensity)
    fun setGlobalAdBlock(enabled: Boolean) = preferences.setGlobalAdBlock(enabled)
    fun setOrbPosition(onRight: Boolean, yFraction: Float) = preferences.setOrbPosition(onRight, yFraction)
    fun markGuideSeen(seen: Boolean = true) = preferences.markGuideSeen(seen)

    suspend fun replaceAllFromBackup(snapshot: BackupSnapshot) {
        db.cardDao().clearAll()
        db.groupDao().clearAll()
        db.noteDao().clearAll()
        db.bookmarkDao().clearAll()
        db.historyDao().clearAll()
        db.siteSettingDao().clearAll()

        if (snapshot.groups.isNotEmpty()) db.groupDao().upsertAll(snapshot.groups)
        if (snapshot.cards.isNotEmpty()) db.cardDao().upsertAll(snapshot.cards)
        if (snapshot.notes.isNotEmpty()) db.noteDao().upsertAll(snapshot.notes)
        if (snapshot.bookmarks.isNotEmpty()) db.bookmarkDao().upsertAll(snapshot.bookmarks)
        if (snapshot.history.isNotEmpty()) db.historyDao().insertAll(snapshot.history)
        if (snapshot.siteSettings.isNotEmpty()) db.siteSettingDao().upsertAll(snapshot.siteSettings)

        preferences.applyRestored(
            nightMode = snapshot.nightMode,
            globalAdBlockEnabled = snapshot.globalAdBlockEnabled,
            orbOnRight = snapshot.orbOnRight,
            orbYFraction = snapshot.orbYFraction
        )
    }
}
