package com.example.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Fetches live Google search suggestions over HTTPS.
 * Callers must never invoke this in private browsing mode.
 */
object SearchSuggestionsClient {
    suspend fun fetch(query: String, limit: Int = 6): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = URL("https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
                useCaches = true
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONArray(body)
            if (root.length() < 2) return@withContext emptyList()
            val items = root.getJSONArray(1)
            buildList(minOf(items.length(), limit)) {
                for (i in 0 until minOf(items.length(), limit)) {
                    val value = items.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }
}
