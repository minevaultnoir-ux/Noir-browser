package com.example.data

import android.net.Uri
import android.util.Patterns
import java.net.URLEncoder
import java.util.Locale

object UrlUtils {
    const val GOOGLE_SEARCH_BASE = "https://www.google.com/search?q="
    private const val MAX_URL_LENGTH = 4096

    /** Strips ASCII control characters (CR, LF, TAB, NUL, etc.) to defeat scheme/header injection. */
    fun stripControlChars(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch.code >= 0x20 && ch.code != 0x7F) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeUserInput(raw: String): String {
        val trimmed = stripControlChars(raw).trim()
        if (trimmed.isEmpty()) return "https://www.google.com"

        val lower = trimmed.lowercase(Locale.US)
        if (isBlockedInternalScheme(lower)) {
            return GOOGLE_SEARCH_BASE + URLEncoder.encode(trimmed, "UTF-8")
        }

        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return if (isSafeHttpUrl(trimmed)) trimmed
            else GOOGLE_SEARCH_BASE + URLEncoder.encode(trimmed, "UTF-8")
        }

        val looksLikeUrl = !trimmed.contains(' ') &&
            (trimmed.contains('.') || lower == "localhost" || lower.startsWith("localhost:")) &&
            Patterns.WEB_URL.matcher(trimmed).matches()

        return if (looksLikeUrl) {
            val upgraded = "https://$trimmed"
            if (isSafeHttpUrl(upgraded)) upgraded
            else GOOGLE_SEARCH_BASE + URLEncoder.encode(trimmed, "UTF-8")
        } else {
            GOOGLE_SEARCH_BASE + URLEncoder.encode(trimmed, "UTF-8")
        }
    }

    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val clean = stripControlChars(url).trim()
        return runCatching {
            val uri = Uri.parse(clean)
            val host = uri.host?.lowercase(Locale.US)
            if (host.isNullOrBlank()) null else host
        }.getOrNull()
    }

    fun displayDomain(url: String?): String {
        val host = extractHost(url) ?: return url.orEmpty().take(36)
        return host.removePrefix("www.")
    }

    fun isSecureUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val clean = stripControlChars(url).trim()
        return runCatching {
            val uri = Uri.parse(clean)
            uri.scheme?.equals("https", ignoreCase = true) == true && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun isGoogleSignInUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = extractHost(url) ?: return false
        val lower = stripControlChars(url).lowercase(Locale.US)
        if (host == "accounts.google.com" || host.endsWith(".accounts.google.com")) return true
        if (host == "accounts.youtube.com" && lower.contains("signin")) return true
        return false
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
        // Remove all ASCII whitespace and control chars before extracting scheme to block "java\tscript:" tricks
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
 * Compact local ad & tracker domain blocker with O(1) HashSet suffix matching
 * and path-prefix rules for first-party telemetry endpoints.
 * No network fetches, no analytics, zero external dependencies.
 */
object AdBlocker {
    private val blockedDomains: Set<String> = hashSetOf(
        // Google Ads & DoubleClick
        "doubleclick.net", "googleadservices.com", "googlesyndication.com",
        "googletagservices.com", "googletagmanager.com", "google-analytics.com",
        "adservice.google.com", "pagead2.googlesyndication.com", "tpc.googlesyndication.com",
        "ads.google.com", "analytics.google.com", "fundingchoicesmessages.google.com",
        // Major ad networks & exchanges
        "adnxs.com", "adsrvr.org", "adform.net", "advertising.com", "adroll.com",
        "adcolony.com", "applovin.com", "appnexus.com", "criteo.com", "criteo.net",
        "casalemedia.com", "clickadu.com", "exoclick.com", "exosrv.com",
        "flashtalking.com", "hilltopads.com", "indexww.com", "lijit.com",
        "media.net", "mgid.com", "moatads.com", "mintegral.com", "monetizer101.com",
        "openx.net", "outbrain.com", "popads.net", "popcash.net", "propellerads.com",
        "pubmatic.com", "quantserve.com", "revcontent.com", "rubiconproject.com",
        "scorecardresearch.com", "serving-sys.com", "sharethrough.com", "smartadserver.com",
        "spotxchange.com", "taboola.com", "teads.tv", "trafficjunky.com", "trafficstars.com",
        "tribalfusion.com", "turn.com", "undertone.com", "unityads.unity3d.com",
        "vungle.com", "yieldmo.com", "zedo.com", "adsterra.com", "highperformanceformat.com",
        "effectivegatecpm.com", "plugrush.com", "juicyads.com", "adcash.com", "bidvertiser.com",
        // Analytics, pixels & trackers
        "amplitude.com", "appsflyer.com", "branch.io", "braze.com", "chartbeat.com",
        "clarity.ms", "comscore.com", "crazyegg.com", "demdex.net", "fullstory.com",
        "heapanalytics.com", "hotjar.com", "inspectlet.com", "kissmetrics.com",
        "krxd.net", "loggly.com", "luckyorange.com", "mixpanel.com", "mouseflow.com",
        "newrelic.com", "nr-data.net", "omtrdc.net", "onesignal.com", "optimizely.com",
        "parsely.com", "pendo.io", "piwik.pro", "rudderstack.com", "segment.io",
        "segment.com", "sentry.io", "statcounter.com", "sumologic.com", "tealiumiq.com",
        "analytics.tiktok.com", "ads.tiktok.com", "pixel.wp.com",
        "connect.facebook.net", "an.facebook.com", "ads.linkedin.com", "px.ads.linkedin.com",
        "ads.pinterest.com", "bat.bing.com", "ads.yahoo.com", "analytics.yahoo.com",
        "amazon-adsystem.com", "assoc-amazon.com", "aax.amazon-adsystem.com",
        "mc.yandex.ru", "ad.mail.ru", "bugsnag.com", "crashlytics.com",
        "adjust.com", "kochava.com", "singular.net", "doubleverify.com", "iasds01.com",
        "integralads.com", "bluekai.com", "rlcdn.com", "tapad.com", "bidswitch.net",
        "gumgum.com", "kargo.com", "nativo.com", "sovrn.com", "triplelift.com",
        "33across.com", "connatix.com", "primis.tech", "playwire.com", "freestar.com",
        "ezoic.net", "ezodn.com", "adthrive.com", "mediavine.com", "nitropay.com",
        "buysellads.com", "carbonads.net", "carbonads.com", "ethicalads.io",
        "admob.com", "inmobi.com", "chartboost.com", "ironsrc.com", "fyber.com",
        "smaato.net", "verve.com", "digitalturbine.com", "pangle.io", "byteoversea.com",
        "pushwoosh.com", "pushcrew.com", "izooto.com", "subscribers.com", "aimtell.com",
        "adblade.com", "adbrn.com", "adf.ly", "bc.vc", "ouo.io", "shorte.st",
        "liveinternet.ru", "histats.com", "sitemeter.com", "quantcast.com", "addthis.com",
        "sharethis.com", "sumome.com", "hello.bar", "privy.com", "optinmonster.com"
    )

    private val blockedHostPaths: List<Pair<String, String>> = listOf(
        "twitter.com" to "/i/jot",
        "x.com" to "/i/jot",
        "yandex.ru" to "/ads"
    )

    fun isBlocked(requestUrl: String?, pageHost: String?): Boolean {
        if (requestUrl.isNullOrBlank()) return false
        val clean = UrlUtils.stripControlChars(requestUrl).trim()
        val uri = runCatching { Uri.parse(clean) }.getOrNull() ?: return false
        val reqHost = uri.host?.lowercase(Locale.US)?.trim('.') ?: return false
        val reqPath = uri.path?.lowercase(Locale.US).orEmpty()

        // Block known ad/telemetry endpoints even on first-party domains
        if (blockedHostPaths.any { (h, p) -> (reqHost == h || reqHost.endsWith(".$h")) && reqPath.startsWith(p) }) {
            return true
        }

        // Check explicit ad subdomain match BEFORE allowing first-party parent domain
        if (matchesBlocklist(reqHost)) {
            return true
        }

        // Never block benign exact first-party requests
        if (pageHost != null && reqHost == pageHost.lowercase(Locale.US).trim('.')) {
            return false
        }
        return false
    }

    fun isBlockedHost(rawHost: String?): Boolean {
        if (rawHost.isNullOrBlank()) return false
        return matchesBlocklist(rawHost.lowercase(Locale.US))
    }

    private fun matchesBlocklist(host: String): Boolean {
        var candidate = host.trim('.')
        while (candidate.isNotEmpty()) {
            if (blockedDomains.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot == candidate.lastIndex) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    fun isAdBlockEnabledForHost(
        host: String?,
        globalEnabled: Boolean,
        siteOverrides: Map<String, Boolean>
    ): Boolean {
        if (!globalEnabled) return false
        if (host.isNullOrBlank()) return true
        val normalized = host.lowercase(Locale.US).removePrefix("www.")
        return siteOverrides[host.lowercase(Locale.US)]
            ?: siteOverrides[normalized]
            ?: true
    }

    val ruleCount: Int get() = blockedDomains.size + blockedHostPaths.size
}
