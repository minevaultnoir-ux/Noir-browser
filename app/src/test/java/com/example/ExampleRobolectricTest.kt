package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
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
    fun `home screen renders liquid bar, round language button, search overlay, menu grid, and downloads`() {
        composeRule.waitForIdle()

        // Single floating Liquid Glass bar: Home | Search | Tab | Menu
        composeRule.onNodeWithTag("nav_home_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_pages_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_more_button").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_switch_button").assertIsDisplayed()
        composeRule.onNodeWithTag("language_switch_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_space_chip").assertIsDisplayed()

        // Toggle day -> dark -> day on Home screen
        composeRule.onNodeWithTag("theme_switch_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_switch_button").performClick()
        composeRule.waitForIdle()

        assertTrue(
            "Expected English display name on default launch",
            composeRule.onAllNodesWithText("Noir Browser").fetchSemanticsNodes().isNotEmpty()
        )

        // Small round liquid language button switches whole app EN -> BN -> EN
        composeRule.onNodeWithTag("language_switch_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected Bangla display name after tap",
            composeRule.onAllNodesWithText("নোয়ার ব্রাউজার").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected EN toggle label while in Bangla mode",
            composeRule.onAllNodesWithText("EN").fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithTag("language_switch_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected English display name after second tap",
            composeRule.onAllNodesWithText("Noir Browser").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected বাং toggle label while in English mode",
            composeRule.onAllNodesWithText("বাং").fetchSemanticsNodes().isNotEmpty()
        )

        // Search overlay rises cleanly and closes on Back
        composeRule.onNodeWithTag("nav_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_overlay_input").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // Tabs screen shows Private button & Space switcher chip
        composeRule.onNodeWithTag("nav_pages_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tabs_space_switcher_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("tabs_private_button").assertIsDisplayed()

        // More menu icon grid -> Downloads full screen
        composeRule.onNodeWithTag("nav_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_downloads").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("downloads_tab_active").assertIsDisplayed()
        composeRule.onNodeWithTag("downloads_tab_completed").assertIsDisplayed()
    }

    @org.junit.Before
    fun resetPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("poth_browser_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `spaces sheet and settings search work cleanly`() {
        composeRule.waitForIdle()

        // Open Spaces sheet from Home chip
        composeRule.onNodeWithTag("home_space_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spaces_sheet").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // Open More menu -> Privacy Report / Usage Stats sheet
        composeRule.onNodeWithTag("nav_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_privacy_report").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("usage_stats_sheet").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // Open More menu -> Settings sheet and confirm search input renders
        composeRule.onNodeWithTag("nav_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_settings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_light").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_dark").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_system").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }
}
