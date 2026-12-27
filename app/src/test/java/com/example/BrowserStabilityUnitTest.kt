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
}
