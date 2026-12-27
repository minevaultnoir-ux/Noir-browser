package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshot(
    val version: Int,
    val exportedAt: Long,
    val cards: List<CardEntity>,
    val groups: List<GroupEntity>,
    val notes: List<NoteEntity>,
    val bookmarks: List<BookmarkEntity>,
    val history: List<HistoryEntity>,
    val siteSettings: List<SiteSettingEntity>,
    val nightMode: Boolean?,
    val globalAdBlockEnabled: Boolean?,
    val orbOnRight: Boolean?,
    val orbYFraction: Float?
)

data class BackupSummary(
    val cardsCount: Int,
    val bookmarksCount: Int,
    val historyCount: Int,
    val notesCount: Int,
    val groupsCount: Int
)

/**
 * Pure org.json backup/restore engine using Android Storage Access Framework URIs.
 * Enforces file size cap, format header check, record count caps, control-char stripping,
 * and strict http/https URL validation on import.
 */
object BackupManager {
    private const val FORMAT_VERSION = 1
    private const val MAX_FILE_BYTES = 8 * 1024 * 1024 // 8 MB cap
    private const val MAX_CARDS = 500
    private const val MAX_GROUPS = 100
    private const val MAX_NOTES = 500
    private const val MAX_BOOKMARKS = 1000
    private const val MAX_HISTORY = 2000
    private const val MAX_SITE_SETTINGS = 500

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        repository: BrowserRepository
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val cards = repository.getAllCards()
            val groups = repository.getAllGroups()
            val notes = repository.getAllNotes()
            val bookmarks = repository.getAllBookmarks()
            val history = repository.getAllHistory()
            val siteSettings = repository.getAllSiteSettings()
            val prefs = repository.prefs.value

            val root = JSONObject().apply {
                put("app", "Nocturne")
                put("version", FORMAT_VERSION)
                put("exportedAt", System.currentTimeMillis())

                put("preferences", JSONObject().apply {
                    put("nightMode", prefs.nightMode)
                    put("globalAdBlockEnabled", prefs.globalAdBlockEnabled)
                    put("orbOnRight", prefs.orbOnRight)
                    put("orbYFraction", prefs.orbYFraction.toDouble())
                })

                put("groups", JSONArray().apply {
                    groups.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("name", g.name)
                            put("colorIndex", g.colorIndex)
                            put("canvasX", g.canvasX.toDouble())
                            put("canvasY", g.canvasY.toDouble())
                            put("createdAt", g.createdAt)
                        })
                    }
                })

                put("cards", JSONArray().apply {
                    cards.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("url", c.url)
                            put("title", c.title)
                            put("purpose", c.purpose)
                            put("isKept", c.isKept)
                            put("isBookmarked", c.isBookmarked)
                            put("groupId", c.groupId ?: JSONObject.NULL)
                            put("canvasX", c.canvasX.toDouble())
                            put("canvasY", c.canvasY.toDouble())
                            put("createdAt", c.createdAt)
                            put("lastActiveAt", c.lastActiveAt)
                            put("backgroundSince", c.backgroundSince ?: JSONObject.NULL)
                            put("sortOrder", c.sortOrder)
                        })
                    }
                })

                put("notes", JSONArray().apply {
                    notes.forEach { n ->
                        put(JSONObject().apply {
                            put("id", n.id)
                            put("text", n.text)
                            put("sourceUrl", n.sourceUrl)
                            put("sourceTitle", n.sourceTitle)
                            put("sourceCardId", n.sourceCardId ?: JSONObject.NULL)
                            put("canvasX", n.canvasX.toDouble())
                            put("canvasY", n.canvasY.toDouble())
                            put("tintIndex", n.tintIndex)
                            put("createdAt", n.createdAt)
                        })
                    }
                })

                put("bookmarks", JSONArray().apply {
                    bookmarks.forEach { b ->
                        put(JSONObject().apply {
                            put("url", b.url)
                            put("title", b.title)
                            put("createdAt", b.createdAt)
                        })
                    }
                })

                put("history", JSONArray().apply {
                    history.forEach { h ->
                        put(JSONObject().apply {
                            put("url", h.url)
                            put("title", h.title)
                            put("domain", h.domain)
                            put("visitedAt", h.visitedAt)
                        })
                    }
                })

                put("siteSettings", JSONArray().apply {
                    siteSettings.forEach { s ->
                        put(JSONObject().apply {
                            put("host", s.host)
                            put("adBlockEnabled", s.adBlockEnabled)
                            put("updatedAt", s.updatedAt)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(root.toString(2).toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open chosen file for writing.")

            BackupSummary(
                cardsCount = cards.size,
                bookmarksCount = bookmarks.size,
                historyCount = history.size,
                notesCount = notes.size,
                groupsCount = groups.size
            )
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        repository: BrowserRepository
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    require(total <= MAX_FILE_BYTES) { "Backup file exceeds 8 MB safety limit." }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            } ?: error("Unable to open chosen file for reading.")

            val root = JSONObject(raw)
            if (root.has("app") && root.optString("app") != "Nocturne") {
                throw IllegalArgumentException("This file is not a Nocturne backup.")
            }

            val version = root.optInt("version", 1)
            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

            val prefsObj = root.optJSONObject("preferences")
            val groups = parseGroups(root.optJSONArray("groups"))
            val cards = parseCards(root.optJSONArray("cards"))
            val notes = parseNotes(root.optJSONArray("notes"))
            val bookmarks = parseBookmarks(root.optJSONArray("bookmarks"))
            val history = parseHistory(root.optJSONArray("history"))
            val siteSettings = parseSiteSettings(root.optJSONArray("siteSettings"))

            val snapshot = BackupSnapshot(
                version = version,
                exportedAt = exportedAt,
                cards = cards,
                groups = groups,
                notes = notes,
                bookmarks = bookmarks,
                history = history,
                siteSettings = siteSettings,
                nightMode = prefsObj?.takeIf { it.has("nightMode") }?.optBoolean("nightMode"),
                globalAdBlockEnabled = prefsObj?.takeIf { it.has("globalAdBlockEnabled") }?.optBoolean("globalAdBlockEnabled"),
                orbOnRight = prefsObj?.takeIf { it.has("orbOnRight") }?.optBoolean("orbOnRight"),
                orbYFraction = prefsObj?.takeIf { it.has("orbYFraction") }?.optDouble("orbYFraction")?.toFloat()
            )

            repository.replaceAllFromBackup(snapshot)

            BackupSummary(
                cardsCount = cards.size,
                bookmarksCount = bookmarks.size,
                historyCount = history.size,
                notesCount = notes.size,
                groupsCount = groups.size
            )
        }
    }

    private fun cleanText(raw: String, maxLen: Int): String =
        UrlUtils.stripControlChars(raw).trim().take(maxLen)

    private fun safeId(raw: String): String? {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "").take(64)
        return cleaned.takeIf { it.isNotEmpty() }
    }

    private fun parseGroups(array: JSONArray?): List<GroupEntity> {
        if (array == null) return emptyList()
        val limit = minOf(array.length(), MAX_GROUPS)
        return buildList {
            for (i in 0 until limit) {
                val obj = array.optJSONObject(i) ?: continue
                val id = safeId(obj.optString("id")) ?: continue
                add(
                    GroupEntity(
                        id = id,
                        name = cleanText(obj.optString("name", "Group"), 40).ifBlank { "Group" },
                        colorIndex = obj.optInt("colorIndex", 0).coerceIn(0, 10),
                        canvasX = obj.optDouble("canvasX", 0.06).toFloat().coerceIn(0.02f, 0.85f),
                        canvasY = obj.optDouble("canvasY", 0.12).toFloat().coerceIn(0.04f, 0.85f),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseCards(array: JSONArray?): List<CardEntity> {
        if (array == null) return emptyList()
        val limit = minOf(array.length(), MAX_CARDS)
        return buildList {
            for (i in 0 until limit) {
                val obj = array.optJSONObject(i) ?: continue
                val id = safeId(obj.optString("id")) ?: continue
                val url = UrlUtils.stripControlChars(obj.optString("url")).trim()
                    .takeIf { UrlUtils.isSafeHttpUrl(it) } ?: continue
                val groupId = if (obj.isNull("groupId")) null else safeId(obj.optString("groupId"))
                val bgSince = if (obj.isNull("backgroundSince")) null else obj.optLong("backgroundSince")
                add(
                    CardEntity(
                        id = id,
                        url = url,
                        title = cleanText(obj.optString("title", UrlUtils.displayDomain(url)), 160),
                        purpose = cleanText(obj.optString("purpose", ""), 120),
                        isKept = obj.optBoolean("isKept", false),
                        isBookmarked = obj.optBoolean("isBookmarked", false),
                        groupId = groupId,
                        canvasX = obj.optDouble("canvasX", 0.08).toFloat().coerceIn(0.02f, 0.82f),
                        canvasY = obj.optDouble("canvasY", 0.14).toFloat().coerceIn(0.04f, 0.85f),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        lastActiveAt = obj.optLong("lastActiveAt", System.currentTimeMillis()),
                        backgroundSince = bgSince,
                        sortOrder = obj.optInt("sortOrder", i)
                    )
                )
            }
        }
    }

    private fun parseNotes(array: JSONArray?): List<NoteEntity> {
        if (array == null) return emptyList()
        val limit = minOf(array.length(), MAX_NOTES)
        return buildList {
            for (i in 0 until limit) {
                val obj = array.optJSONObject(i) ?: continue
                val id = safeId(obj.optString("id")) ?: continue
                val text = cleanText(obj.optString("text"), 1200).takeIf { it.isNotEmpty() } ?: continue
                val sourceUrl = UrlUtils.stripControlChars(obj.optString("sourceUrl")).trim()
                    .takeIf { UrlUtils.isSafeHttpUrl(it) } ?: ""
                val sourceCardId = if (obj.isNull("sourceCardId")) null else safeId(obj.optString("sourceCardId"))
                add(
                    NoteEntity(
                        id = id,
                        text = text,
                        sourceUrl = sourceUrl,
                        sourceTitle = cleanText(obj.optString("sourceTitle", UrlUtils.displayDomain(sourceUrl)), 140),
                        sourceCardId = sourceCardId,
                        canvasX = obj.optDouble("canvasX", 0.12).toFloat().coerceIn(0.02f, 0.80f),
                        canvasY = obj.optDouble("canvasY", 0.45).toFloat().coerceIn(0.04f, 0.85f),
                        tintIndex = obj.optInt("tintIndex", 0).coerceIn(0, 10),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseBookmarks(array: JSONArray?): List<BookmarkEntity> {
        if (array == null) return emptyList()
        val limit = minOf(array.length(), MAX_BOOKMARKS)
        return buildList {
            for (i in 0 until limit) {
                val obj = array.optJSONObject(i) ?: continue
                val url = UrlUtils.stripControlChars(obj.optString("url")).trim()
                    .takeIf { UrlUtils.isSafeHttpUrl(it) } ?: continue
                add(
                    BookmarkEntity(
                        url = url,
                        title = cleanText(obj.optString("title", UrlUtils.displayDomain(url)), 160),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseHistory(array: JSONArray?): List<HistoryEntity> {
        if (array == null) return emptyList()
        val limit = minOf(array.length(), MAX_HISTORY)
        return buildList {
            for (i in 0 until limit) {
                val obj = array.optJSONObject(i) ?: continue
                val url = UrlUtils.stripControlChars(obj.optString("url")).trim()
                    .takeIf { UrlUtils.isSafeHttpUrl(it) } ?: continue
                add(
                    HistoryEntity(
                        url = url,
                        title = cleanText(obj.optString("title", UrlUtils.displayDomain(url)), 160),
                        domain = cleanText(obj.optString("domain", UrlUtils.displayDomain(url)), 120),
                        visitedAt = obj.optLong("visitedAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseSiteSettings(array: JSONArray?): List<SiteSettingEntity> {
        if (array == null) return emptyList()
        val limit = minOf(array.length(), MAX_SITE_SETTINGS)
        return buildList {
            for (i in 0 until limit) {
                val obj = array.optJSONObject(i) ?: continue
                val host = cleanText(obj.optString("host"), 120).lowercase().takeIf { it.isNotBlank() } ?: continue
                if (!host.matches(Regex("^[a-z0-9.-]+$"))) continue
                add(
                    SiteSettingEntity(
                        host = host,
                        adBlockEnabled = obj.optBoolean("adBlockEnabled", true),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }
}
