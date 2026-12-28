package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.AutoClosePolicy
import com.example.core.SearchProvider
import com.example.core.ThemeMode
import com.example.core.UrlResolver
import com.example.core.VelaSettings
import com.example.engine.ContentShield
import com.example.engine.DownloadEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VelaUnitTest {

    @Test
    fun `url resolver handles domains, queries, and blocks unsafe schemes`() {
        assertTrue(UrlResolver.isBlockedScheme("javascript:alert(1)"))
        assertTrue(UrlResolver.isBlockedScheme("file:///etc/passwd"))
        assertFalse(UrlResolver.isSafeWebUrl("ftp://example.com"))
        assertEquals("https://apple.com", UrlResolver.resolveInput("apple.com", SearchProvider.GOOGLE))
        assertTrue(UrlResolver.resolveInput("ios safari", SearchProvider.DUCKDUCKGO).startsWith("https://duckduckgo.com/?q="))
        assertTrue(UrlResolver.isHttps("https://example.com"))
        assertFalse(UrlResolver.isHttps("http://example.com"))
        assertEquals("example.com", UrlResolver.displayHost("https://www.example.com/path"))
    }

    @Test
    fun `content shield blocks known trackers and preserves auth and first-party hosts`() {
        assertTrue(ContentShield.shouldBlock("pagead2.googlesyndication.com", "example.com"))
        assertTrue(ContentShield.shouldBlock("ads.doubleclick.net", "news.org"))
        assertFalse(ContentShield.shouldBlock("accounts.google.com", "example.com"))
        assertFalse(ContentShield.shouldBlock("doubleclick.net", "doubleclick.net"))
        assertFalse(ContentShield.shouldBlock("www.youtube.com", "www.youtube.com"))
    }

    @Test
    fun `settings defaults to light day mode and persists updates`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("vela_browser_settings", Context.MODE_PRIVATE).edit().clear().commit()

        val settings = VelaSettings(ctx)
        assertEquals(ThemeMode.LIGHT, settings.config.value.themeMode)
        assertEquals(SearchProvider.GOOGLE, settings.config.value.searchProvider)
        assertEquals(AutoClosePolicy.MANUAL, settings.config.value.autoClosePolicy)

        settings.setThemeMode(ThemeMode.DARK)
        settings.setSearchProvider(SearchProvider.BRAVE)
        settings.setTextZoom(200)
        assertEquals(150, settings.config.value.textZoom)

        val reloaded = VelaSettings(ctx)
        assertEquals(ThemeMode.DARK, reloaded.config.value.themeMode)
        assertEquals(SearchProvider.BRAVE, reloaded.config.value.searchProvider)
        assertEquals(150, reloaded.config.value.textZoom)
    }

    @Test
    fun `download engine sanitizes names and formats sizes`() {
        val clean = DownloadEngine.sanitizeName("../../evil:file?.apk")
        assertFalse(clean.contains(".."))
        assertFalse(clean.contains("/"))
        assertTrue(clean.endsWith(".apk"))
        assertEquals("application/vnd.android.package-archive", DownloadEngine.resolveMime("app.apk"))
        assertEquals("1.5 MB", DownloadEngine.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("—", DownloadEngine.formatBytes(-1L))
    }
}
