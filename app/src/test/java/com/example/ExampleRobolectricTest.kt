package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.BrowserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name is Noir Browser`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Noir Browser", appName)
    }

    @Test
    fun `home screen defaults to English, renders capsule bar, switches language in Settings, and navigates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_capsule_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_pages").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_more").assertIsDisplayed()

        assertTrue(
            "Expected English display name on default launch",
            composeRule.onAllNodesWithText("Noir Browser").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected English search prompt on default launch",
            composeRule.onAllNodesWithText("Type here to search").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected English bottom bar label 'Open pages'",
            composeRule.onAllNodesWithText("Open pages").fetchSemanticsNodes().isNotEmpty()
        )

        // Open Pages empty state
        composeRule.onNodeWithTag("nav_pages").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pages_screen").assertIsDisplayed()

        // Return Home via bottom capsule bar
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Open More menu and verify Desktop site switch is present
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("more_desktop_switch").assertIsDisplayed()

        // Open Settings -> switch English -> Bangla and verify persistence
        composeRule.onNodeWithTag("more_settings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lang_bn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("bn", BrowserPreferences(context).state.value.language)
        assertTrue(
            "Expected Bangla display name after switching language in Settings",
            composeRule.onAllNodesWithText("নোয়ার ব্রাউজার").fetchSemanticsNodes().isNotEmpty()
        )

        // Switch back Bangla -> English and verify persistence
        composeRule.onNodeWithTag("settings_lang_en").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("en", BrowserPreferences(context).state.value.language)
        assertTrue(
            "Expected English display name after switching back in Settings",
            composeRule.onAllNodesWithText("Noir Browser").fetchSemanticsNodes().isNotEmpty()
        )

        // Close Settings via Back, then open Downloads sheet safely
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_downloads").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected Downloads title visible",
            composeRule.onAllNodesWithText("Downloads").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
