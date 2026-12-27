package com.example.data

import android.net.Uri
import android.util.Patterns
import java.net.URLEncoder
import java.util.Locale

object UrlUtils {
    private const val MAX_URL_LENGTH = 4096

    fun stripControlChars(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch.code >= 0x20 && ch.code != 0x7F) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeUserInput(raw: String, engine: SearchEngine = SearchEngine.GOOGLE): String {
        val trimmed = stripControlChars(raw).trim()
        if (trimmed.isEmpty()) return "https://www.google.com"

        val lower = trimmed.lowercase(Locale.US)
        if (isBlockedInternalScheme(lower)) {
            return engine.queryUrl + URLEncoder.encode(trimmed, "UTF-8")
        }

        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return if (isSafeHttpUrl(trimmed)) trimmed
            else engine.queryUrl + URLEncoder.encode(trimmed, "UTF-8")
        }

        val looksLikeUrl = !trimmed.contains(' ') &&
            (trimmed.contains('.') || lower == "localhost" || lower.startsWith("localhost:")) &&
            Patterns.WEB_URL.matcher(trimmed).matches()

        return if (looksLikeUrl) {
            val upgraded = "https://$trimmed"
            if (isSafeHttpUrl(upgraded)) upgraded
            else engine.queryUrl + URLEncoder.encode(trimmed, "UTF-8")
        } else {
            engine.queryUrl + URLEncoder.encode(trimmed, "UTF-8")
        }
    }

    fun googleTranslateToBanglaUrl(targetUrl: String): String {
        val clean = stripControlChars(targetUrl).trim()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return "https://translate.google.com/translate?sl=auto&tl=bn&u=$encoded"
    }

    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val clean = stripControlChars(url).trim()
        return runCatching {
            val host = Uri.parse(clean).host?.lowercase(Locale.US)
            if (host.isNullOrBlank()) null else host
        }.getOrNull()
    }

    fun displayDomain(url: String?): String {
        val host = extractHost(url) ?: return url.orEmpty().take(36)
        return host.removePrefix("www.").removePrefix("m.")
    }

    fun isSecureUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val clean = stripControlChars(url).trim()
        return runCatching {
            val uri = Uri.parse(clean)
            uri.scheme?.equals("https", ignoreCase = true) == true && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun isSafeHttpUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val clean = stripControlChars(url).trim()
        if (clean.length > MAX_URL_LENGTH) return false
        return runCatching {
            val uri = Uri.parse(clean)
            val scheme = uri.scheme?.lowercase(Locale.US)
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun isBlockedInternalScheme(url: String?): Boolean {
        if (url.isNullOrBlank()) return true
        val collapsed = buildString(url.length) {
            for (ch in url) {
                if (ch.code > 0x20 && ch.code != 0x7F) append(ch)
            }
        }.lowercase(Locale.US)
        return collapsed.startsWith("javascript:") ||
            collapsed.startsWith("file:") ||
            collapsed.startsWith("content:") ||
            collapsed.startsWith("vbscript:") ||
            collapsed.startsWith("data:") ||
            collapsed.startsWith("jar:") ||
            collapsed.startsWith("ftp:") ||
            collapsed.startsWith("asset:") ||
            collapsed.startsWith("android-app:") ||
            collapsed.startsWith("about:srcdoc")
    }
}

/**
 * Small local ad & tracker domain blocklist.
 * Note: does not claim to block all ads (e.g., YouTube video ads may still appear).
 */
object AdBlocker {
    private val blockedDomains: Set<String> = hashSetOf(
        "doubleclick.net", "googleadservices.com", "googlesyndication.com",
        "googletagservices.com", "googletagmanager.com", "google-analytics.com",
        "adservice.google.com", "pagead2.googlesyndication.com", "ads.google.com",
        "adnxs.com", "adsrvr.org", "adform.net", "advertising.com", "adroll.com",
        "criteo.com", "criteo.net", "casalemedia.com", "clickadu.com", "exoclick.com",
        "media.net", "mgid.com", "moatads.com", "openx.net", "outbrain.com",
        "popads.net", "popcash.net", "propellerads.com", "pubmatic.com", "quantserve.com",
        "revcontent.com", "rubiconproject.com", "scorecardresearch.com", "taboola.com",
        "teads.tv", "trafficjunky.com", "yieldmo.com", "adsterra.com", "adcash.com",
        "amplitude.com", "appsflyer.com", "branch.io", "chartbeat.com", "clarity.ms",
        "comscore.com", "crazyegg.com", "demdex.net", "fullstory.com", "hotjar.com",
        "mixpanel.com", "newrelic.com", "nr-data.net", "onesignal.com", "segment.io",
        "statcounter.com", "analytics.tiktok.com", "ads.tiktok.com", "connect.facebook.net",
        "an.facebook.com", "ads.linkedin.com", "bat.bing.com", "amazon-adsystem.com",
        "mc.yandex.ru", "ad.mail.ru", "adjust.com", "doubleverify.com", "integralads.com",
        "bluekai.com", "tapad.com", "bidswitch.net", "gumgum.com", "sovrn.com",
        "triplelift.com", "ezoic.net", "adthrive.com", "mediavine.com", "admob.com",
        "inmobi.com", "chartboost.com", "ironsrc.com", "unityads.unity3d.com", "vungle.com",
        "addthis.com", "sharethis.com", "optinmonster.com"
    )

    fun isBlocked(requestUrl: String?, pageHost: String?): Boolean {
        if (requestUrl.isNullOrBlank()) return false
        val reqHost = UrlUtils.extractHost(requestUrl) ?: return false
        if (matches(reqHost)) return true
        if (pageHost != null && reqHost == pageHost.lowercase(Locale.US).trim('.')) return false
        return false
    }

    fun isBlockedHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        return matches(host.lowercase(Locale.US))
    }

    private fun matches(host: String): Boolean {
        var candidate = host.trim('.')
        while (candidate.isNotEmpty()) {
            if (blockedDomains.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot == candidate.lastIndex) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }
}
