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
    fun `home screen renders visibly and switches language cleanly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        assertTrue(
            "Expected Bangla display name on default launch",
            composeRule.onAllNodesWithText("নোয়ার ব্রাউজার").fetchSemanticsNodes().isNotEmpty()
        )

        // Toggle Bangla -> English
        composeRule.onNodeWithTag("language_switch_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected English display name after language switch",
            composeRule.onAllNodesWithText("Noir Browser").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
