package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.browser.SafeWebViewFactory
import com.example.data.AdBlocker
import com.example.data.BrowserPreferences
import com.example.data.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrowserStabilityUnitTest {

    @Test
    fun `adblocker blocks known ad domain but allows same-host first-party requests`() {
        assertTrue(AdBlocker.isBlocked("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "example.com"))
        assertTrue(AdBlocker.isBlocked("https://ads.doubleclick.net/track", "news.example.com"))
        assertFalse(AdBlocker.isBlocked("https://doubleclick.net/self-resource", "doubleclick.net"))
        assertFalse(AdBlocker.isBlocked("https://www.youtube.com/watch?v=dQw4w9WgXcQ", "www.youtube.com"))
    }

    @Test
    fun `url utils blocks dangerous schemes and normalizes user queries`() {
        assertTrue(UrlUtils.isBlockedInternalScheme("javascript:alert(1)"))
        assertTrue(UrlUtils.isBlockedInternalScheme("  j a v a s c r i p t : alert(1)"))
        assertTrue(UrlUtils.isBlockedInternalScheme("file:///etc/passwd"))
        assertTrue(UrlUtils.isBlockedInternalScheme("content://media/external"))
        assertFalse(UrlUtils.isSafeHttpUrl("ftp://example.com/file"))
        assertTrue(UrlUtils.isSafeHttpUrl("https://m.youtube.com"))
        assertTrue(UrlUtils.isSecureUrl("https://m.youtube.com"))
        assertFalse(UrlUtils.isSecureUrl("http://example.com"))
        assertEquals("https://example.com", UrlUtils.normalizeUserInput("example.com"))
        assertTrue(UrlUtils.normalizeUserInput("bangla news").startsWith("https://www.google.com/search?q="))
    }

    @Test
    fun `download filename sanitization preserves extensions and strips traversal`() {
        val longName = "a".repeat(90) + ".pdf"
        val sanitized = SafeWebViewFactory.sanitizeDownloadName(longName)
        assertTrue("Expected .pdf extension preserved, got $sanitized", sanitized.endsWith(".pdf"))
        assertTrue("Expected trimmed filename length <= 70, got ${sanitized.length}", sanitized.length <= 70)

        val traversal = "../../secret/my report:final?.jpg"
        val cleanTraversal = SafeWebViewFactory.sanitizeDownloadName(traversal)
        assertFalse(cleanTraversal.contains(".."))
        assertFalse(cleanTraversal.contains("/"))
        assertTrue(cleanTraversal.endsWith(".jpg"))

        assertEquals("download", SafeWebViewFactory.sanitizeDownloadName("..."))
    }

    @Test
    fun `browser preferences defaults to English and persists optional Bangla selection`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("poth_browser_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val initial = BrowserPreferences(context)
        assertEquals("en", initial.state.value.language)

        initial.setLanguage("bn")
        val reloadedBangla = BrowserPreferences(context)
        assertEquals("bn", reloadedBangla.state.value.language)

        reloadedBangla.setLanguage("unknown")
        val reloadedFallback = BrowserPreferences(context)
        assertEquals("en", reloadedFallback.state.value.language)
    }

    @Test
    fun `adblocker never blocks login or oauth hosts`() {
        assertFalse(AdBlocker.isBlocked("https://accounts.google.com/o/oauth2/auth", "example.com"))
        assertFalse(AdBlocker.isBlocked("https://www.recaptcha.net/recaptcha/api.js", "accounts.google.com"))
        assertFalse(AdBlocker.isBlocked("https://challenges.cloudflare.com/turnstile", "login.example.com"))
        assertTrue(AdBlocker.totalRuleCount() >= 80)
    }

    @Test
    fun `qr code generator encodes valid square matrix for links`() {
        val matrix = com.example.browser.QrCodeGenerator.encode("https://example.com")
        org.junit.Assert.assertNotNull(matrix)
        assertTrue(matrix!!.size >= 21)
        assertTrue(matrix.isDark(0, 0)) // top-left finder corner
    }

    @Test
    fun `profile manager isolates space names and sanitizes ids`() {
        assertEquals("Default", com.example.browser.ProfileManager.profileNameForSpace("default"))
        val p1 = com.example.browser.ProfileManager.profileNameForSpace("space A/1")
        val p2 = com.example.browser.ProfileManager.profileNameForSpace("space_B")
        assertTrue(p1.startsWith("noir_space_"))
        assertTrue(p1 != p2)
    }

    @Test
    fun `downloader formats byte sizes cleanly`() {
        assertEquals("512 B", com.example.browser.ResumableDownloader.formatBytes(512L))
        assertEquals("2 KB", com.example.browser.ResumableDownloader.formatBytes(2048L))
        assertEquals("1.5 MB", com.example.browser.ResumableDownloader.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("—", com.example.browser.ResumableDownloader.formatBytes(-1L))
    }

    @Test
    fun `adblocker allows twitter short links and resolves apk mime`() {
        assertFalse(AdBlocker.isBlocked("https://t.co/abc123", "x.com"))
        assertEquals(
            "application/vnd.android.package-archive",
            com.example.browser.ResumableDownloader.resolveMime("NoirApp.APK")
        )
    }

    @Test
    fun `browser preferences clamps text zoom and persists active space`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("poth_browser_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val prefs = BrowserPreferences(context)
        assertEquals(BrowserPreferences.APPEARANCE_LIGHT, prefs.state.value.appearanceMode)
        assertFalse(prefs.state.value.nightMode)

        prefs.setTextZoom(300)
        assertEquals(160, prefs.state.value.textZoom)
        prefs.setTextZoom(20)
        assertEquals(70, prefs.state.value.textZoom)

        prefs.setLanguage("bn")
        prefs.setActiveSpaceId("space_timber")
        prefs.setAppearanceMode(BrowserPreferences.APPEARANCE_DARK)
        prefs.setAutoCloseTabsMode(BrowserPreferences.AUTO_CLOSE_1W)
        prefs.setPrivateLock(true)

        val reloaded = BrowserPreferences(context)
        assertEquals("bn", reloaded.state.value.language)
        assertEquals("space_timber", reloaded.state.value.activeSpaceId)
        assertTrue(reloaded.state.value.nightMode)
        assertEquals(BrowserPreferences.APPEARANCE_DARK, reloaded.state.value.appearanceMode)
        reloaded.setAppearanceMode("invalid_mode")
        assertEquals(BrowserPreferences.APPEARANCE_LIGHT, reloaded.state.value.appearanceMode)
        assertFalse(reloaded.state.value.nightMode)
        reloaded.setAppearanceMode(BrowserPreferences.APPEARANCE_DARK)
        assertEquals(BrowserPreferences.AUTO_CLOSE_1W, reloaded.state.value.autoCloseTabsMode)
        assertTrue(reloaded.state.value.privateLockEnabled)
        assertEquals(70, reloaded.state.value.textZoom)
        assertEquals(null, BrowserPreferences.autoCloseThresholdMs(BrowserPreferences.AUTO_CLOSE_NEVER))
        assertEquals(7L * 24L * 60L * 60L * 1000L, BrowserPreferences.autoCloseThresholdMs(BrowserPreferences.AUTO_CLOSE_1W))
        assertTrue(UrlUtils.translateUrl("https://example.com", "bn").contains("tl=bn"))
        assertTrue(UrlUtils.translateUrl("https://example.com", "en").contains("tl=en"))
    }

    @Test
    fun `adblocker fast host path preserves login hosts and blocks trackers`() {
        assertTrue(AdBlocker.isBlockedHostForPage("pagead2.googlesyndication.com", "example.com"))
        assertFalse(AdBlocker.isBlockedHostForPage("example.com", "example.com"))
        assertFalse(AdBlocker.isBlockedHostForPage("accounts.google.com", "example.com"))
        assertFalse(AdBlocker.isBlockedHostForPage("doubleclick.net", "accounts.google.com"))
    }

    @Test
    fun `browser diagnostics records renderer crash and memory trim events`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val before = com.example.browser.BrowserDiagnostics.snapshot(context, liveWebViews = 2)
        com.example.browser.BrowserDiagnostics.recordRendererCrash("tab-123456", didCrash = true, priorityAtExit = 2)
        com.example.browser.BrowserDiagnostics.recordMemoryTrim(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        val after = com.example.browser.BrowserDiagnostics.snapshot(context, liveWebViews = 1)
        assertEquals(before.rendererCrashes + 1, after.rendererCrashes)
        assertEquals(before.memoryTrims + 1, after.memoryTrims)
        assertEquals(1, after.liveWebViews)
        assertTrue(after.lastError.contains("renderer_crash"))
    }
}
