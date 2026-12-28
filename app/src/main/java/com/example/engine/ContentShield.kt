package com.example.engine

/**
 * Lightweight, allocation-minimal tracker & ad domain shield.
 * Strictly preserves login, OAuth, CAPTCHA, and first-party resources.
 */
object ContentShield {

    private val AUTH_ALLOWLIST = setOf(
        "accounts.google.com",
        "oauth2.googleapis.com",
        "apis.google.com",
        "login.microsoftonline.com",
        "appleid.apple.com",
        "recaptcha.net",
        "challenges.cloudflare.com",
        "hcaptcha.com",
        "t.co"
    )

    private val BLOCKED_SUFFIXES = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "adservice.google.com",
        "adnxs.com",
        "adsrvr.org",
        "advertising.com",
        "adform.net",
        "adroll.com",
        "adcolony.com",
        "amazon-adsystem.com",
        "applovin.com",
        "appnexus.com",
        "taboola.com",
        "outbrain.com",
        "mgid.com",
        "revcontent.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "media.net",
        "moatads.com",
        "scorecardresearch.com",
        "quantserve.com",
        "chartbeat.com",
        "chartbeat.net",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "bugsnag.com",
        "branch.io",
        "appsflyer.com",
        "adjust.com",
        "kochava.com",
        "onesignal.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "exoclick.com",
        "trafficjunky.net",
        "zedo.com",
        "bidswitch.net",
        "lijit.com",
        "yieldmo.com",
        "teads.tv",
        "sharethrough.com",
        "triplelift.com",
        "smartadserver.com",
        "spotxchange.com",
        "liveramp.com",
        "bluekai.com",
        "krxd.net",
        "demdex.net",
        "omtrdc.net",
        "rlcdn.com",
        "crwdcntrl.net",
        "turn.com",
        "mathtag.com",
        "advertising.yahoo.com",
        "ads.yahoo.com",
        "ads.linkedin.com",
        "px.ads.linkedin.com",
        "ads-twitter.com",
        "analytics.twitter.com",
        "analytics.tiktok.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "unityads.unity3d.com",
        "vungle.com",
        "ironsrc.com",
        "inmobi.com",
        "chartboost.com"
    )

    fun shouldBlock(requestHost: String, pageHost: String): Boolean {
        val req = requestHost.lowercase().trim()
        if (req.isEmpty()) return false
        val page = pageHost.lowercase().trim()

        if (matchesAny(page, AUTH_ALLOWLIST) || matchesAny(req, AUTH_ALLOWLIST)) return false
        if (page.isNotEmpty() && (req == page || req.endsWith(".$page"))) return false

        return matchesAny(req, BLOCKED_SUFFIXES)
    }

    private fun matchesAny(host: String, domains: Set<String>): Boolean {
        if (host.isEmpty()) return false
        var candidate = host
        while (candidate.contains('.')) {
            if (candidate in domains) return true
            candidate = candidate.substringAfter('.')
        }
        return false
    }

    const val COSMETIC_CLEANUP_JS = """
        (function() {
          try {
            if (document.getElementById('__vela_shield_css')) return;
            var style = document.createElement('style');
            style.id = '__vela_shield_css';
            style.textContent = 'ins.adsbygoogle, iframe[src*="doubleclick"], iframe[src*="googlesyndication"], div[id^="google_ads_"], .adsbygoogle, [data-ad-slot] { display: none !important; }';
            (document.head || document.documentElement).appendChild(style);
          } catch (e) {}
        })();
    """
}
