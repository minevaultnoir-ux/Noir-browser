package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object SearchSuggest {

    suspend fun fetchRemote(query: String): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(clean, Charsets.UTF_8.name())
            val conn = (URL("https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext emptyList()
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONArray(text)
                val items = root.optJSONArray(1) ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until minOf(items.length(), 5)) {
                        val value = items.optString(i).trim()
                        if (value.isNotEmpty()) add(value)
                    }
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }
}
