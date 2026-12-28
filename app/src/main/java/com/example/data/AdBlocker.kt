package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Patterns
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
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

    fun googleTranslateToBanglaUrl(targetUrl: String): String = translateUrl(targetUrl, "bn")

    fun translateUrl(targetUrl: String, targetLang: String): String {
        val clean = stripControlChars(targetUrl).trim()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val lang = if (targetLang == "bn") "bn" else "en"
        return "https://translate.google.com/translate?sl=auto&tl=$lang&u=$encoded"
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
 * Stronger local + updatable ad, popup, forced-redirect, and tracker blocker.
 * Never blocks login/OAuth hosts so sign-in pages stay intact.
 */
object AdBlocker {
    private val defaultBlockedDomains: Set<String> = hashSetOf(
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
        "addthis.com", "sharethis.com", "optinmonster.com", "popunder.net", "yllix.com",
        "admaven.com", "hilltopads.com", "monetag.com", "clickaine.com", "juicyads.com",
        "adcolony.com", "mopub.com", "flurry.com", "heapanalytics.com", "bugsnag.com",
        "sentry.io", "branch.io", "braze.com", "leanplum.com", "kochava.com", "singular.net",
        "telemetry.microsoft.com", "events.data.microsoft.com", "pixel.advertising.com",
        "track.hubspot.com", "px.ads.linkedin.com", "tr.snapchat.com"
    )

    // Never block authentication/login/captcha hosts so sign-in pages always work
    private val loginAllowHosts: Set<String> = hashSetOf(
        "accounts.google.com", "oauth2.googleapis.com", "apis.google.com",
        "ssl.gstatic.com", "www.gstatic.com", "gstatic.com",
        "login.microsoftonline.com", "login.live.com", "appleid.apple.com",
        "github.com", "www.recaptcha.net", "recaptcha.net", "challenges.cloudflare.com",
        "hcaptcha.com", "newassets.hcaptcha.com"
    )

    @Volatile
    private var dynamicDomains: Set<String> = emptySet()

    fun loadSavedFilterList(context: Context) {
        runCatching {
            val file = File(context.filesDir, "adblock_hosts.txt")
            if (!file.exists()) return
            val parsed = HashSet<String>()
            file.useLines { lines ->
                lines.forEach { raw ->
                    val host = parseHostRule(raw)
                    if (host != null && host !in loginAllowHosts) parsed.add(host)
                }
            }
            if (parsed.isNotEmpty()) dynamicDomains = parsed
        }
    }

    /**
     * Downloads an updated host/domain filter list (hosts format or AdBlock `||domain^` syntax).
     * Returns number of rules loaded, or -1 on network failure.
     */
    fun updateFilterListFromUrl(context: Context, listUrl: String): Int {
        if (!UrlUtils.isSecureUrl(listUrl)) return -1
        return runCatching {
            val conn = (URL(listUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
            }
            val parsed = HashSet<String>()
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching -1
                conn.inputStream.bufferedReader().useLines { lines ->
                    lines.take(80_000).forEach { raw ->
                        val host = parseHostRule(raw)
                        if (host != null && host !in loginAllowHosts) parsed.add(host)
                    }
                }
            } finally {
                conn.disconnect()
            }
            if (parsed.size >= 50) {
                File(context.filesDir, "adblock_hosts.txt").writeText(parsed.joinToString("\n"))
                dynamicDomains = parsed
                parsed.size
            } else -1
        }.getOrDefault(-1)
    }

    fun totalRuleCount(): Int = defaultBlockedDomains.size + dynamicDomains.size

    private fun parseHostRule(line: String): String? {
        var clean = line.trim().lowercase(Locale.US)
        if (clean.isEmpty() || clean.startsWith("#") || clean.startsWith("!") || clean.startsWith("@@")) return null
        if (clean.startsWith("0.0.0.0 ") || clean.startsWith("127.0.0.1 ")) {
            clean = clean.substringAfter(' ').trim().substringBefore(' ')
        } else if (clean.startsWith("||")) {
            clean = clean.removePrefix("||").substringBefore('^').substringBefore('/')
        }
        return if (clean.contains('.') && !clean.contains(' ') && !clean.contains('*')) clean else null
    }

    fun isBlocked(requestUrl: String?, pageHost: String?): Boolean {
        if (requestUrl.isNullOrBlank()) return false
        val reqHost = UrlUtils.extractHost(requestUrl) ?: return false
        return isBlockedHostForPage(reqHost, pageHost)
    }

    /**
     * Fast path for WebView.shouldInterceptRequest where Chromium already parsed request.url.host,
     * avoiding redundant stripControlChars + Uri.parse allocations on every subresource.
     */
    fun isBlockedHostForPage(rawReqHost: String?, pageHost: String?): Boolean {
        if (rawReqHost.isNullOrBlank()) return false
        val reqHost = rawReqHost.lowercase(Locale.US).trim('.')
        if (reqHost.isEmpty() || reqHost in loginAllowHosts) return false
        if (pageHost != null) {
            val cleanPage = pageHost.lowercase(Locale.US).trim('.')
            if (reqHost == cleanPage || cleanPage in loginAllowHosts) return false
        }
        return matches(reqHost)
    }

    fun isBlockedHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val clean = host.lowercase(Locale.US).trim('.')
        if (clean in loginAllowHosts) return false
        return matches(clean)
    }

    private fun matches(host: String): Boolean {
        var candidate = host.trim('.')
        while (candidate.isNotEmpty()) {
            if (defaultBlockedDomains.contains(candidate) || dynamicDomains.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot == candidate.lastIndex) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }
}
