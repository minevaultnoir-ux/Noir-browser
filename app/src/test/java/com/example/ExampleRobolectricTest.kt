package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
    fun `home screen renders visibly, switches language, and navigates core screens`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_pages").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_more").assertIsDisplayed()
        assertTrue(
            "Expected Bangla display name on default launch",
            composeRule.onAllNodesWithText("নোয়ার ব্রাউজার").fetchSemanticsNodes().isNotEmpty()
        )

        // Switch Bangla -> English
        composeRule.onNodeWithTag("language_switch_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected English display name after language switch",
            composeRule.onAllNodesWithText("Noir Browser").fetchSemanticsNodes().isNotEmpty()
        )

        // Open Pages empty state
        composeRule.onNodeWithTag("nav_pages").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_pages_screen").assertIsDisplayed()

        // Return Home via bottom bar
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Open More menu and verify Desktop site switch is present
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("more_desktop_switch").assertIsDisplayed()

        // Open Downloads sheet safely
        composeRule.onNodeWithTag("more_downloads").performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected Downloads title visible",
            composeRule.onAllNodesWithText("Downloads").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
