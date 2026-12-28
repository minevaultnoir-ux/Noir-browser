package com.example.core

import android.net.Uri
import java.net.URLEncoder

object UrlResolver {

    private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "content:", "data:", "vbscript:")

    fun isBlockedScheme(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val normalized = raw.lowercase().filterNot { it.isWhitespace() }
        return BLOCKED_SCHEMES.any { normalized.startsWith(it) }
    }

    fun isSafeWebUrl(raw: String?): Boolean {
        if (raw.isNullOrBlank() || isBlockedScheme(raw)) return false
        val lower = raw.trim().lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    fun isHttps(raw: String?): Boolean = raw?.trim()?.lowercase()?.startsWith("https://") == true

    fun resolveInput(raw: String, provider: SearchProvider): String {
        val text = raw.trim()
        if (text.isBlank()) return ""
        if (isBlockedScheme(text)) return buildSearchUrl(text, provider)

        if (text.startsWith("https://", ignoreCase = true) || text.startsWith("http://", ignoreCase = true)) {
            return text
        }

        val hasNoSpaces = !text.any { it.isWhitespace() }
        val looksLikeDomain = hasNoSpaces && (
            text.contains('.') && text.substringAfterLast('.').length >= 2 ||
                text.equals("localhost", ignoreCase = true) ||
                text.startsWith("localhost:", ignoreCase = true)
            )

        return if (looksLikeDomain) {
            val scheme = if (text.startsWith("localhost", ignoreCase = true)) "http://" else "https://"
            "$scheme$text"
        } else {
            buildSearchUrl(text, provider)
        }
    }

    fun buildSearchUrl(query: String, provider: SearchProvider): String {
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        return "${provider.searchUrlPrefix}$encoded"
    }

    fun buildTranslateUrl(url: String, targetLang: String = "en"): String {
        val encoded = URLEncoder.encode(url, Charsets.UTF_8.name())
        return "https://translate.google.com/translate?sl=auto&tl=$targetLang&u=$encoded"
    }

    fun extractHost(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            val uri = Uri.parse(if (raw.contains("://")) raw else "https://$raw")
            uri.host.orEmpty().lowercase()
        }.getOrDefault("")
    }

    fun displayHost(raw: String?): String {
        val host = extractHost(raw)
        return host.removePrefix("www.").removePrefix("m.").ifBlank { raw.orEmpty() }
    }

    fun looksLikeClipboardUrl(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed.length > 1024 || trimmed.contains('\n')) return false
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            (!trimmed.contains(' ') && trimmed.contains('.') && trimmed.substringAfterLast('.').length in 2..8)
    }
}
