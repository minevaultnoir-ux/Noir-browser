package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VelaUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun reset() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("vela_browser_settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `app name is Vela`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Vela", ctx.getString(R.string.app_name))
    }

    @Test
    fun `start page, address overlay, tab grid, menu, library, and settings all work`() {
        rule.waitForIdle()

        // Start Page & floating toolbar
        rule.onNodeWithTag("start_group_chip").assertIsDisplayed()
        rule.onNodeWithTag("start_theme_toggle").assertIsDisplayed()
        rule.onNodeWithTag("privacy_report_card").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("address_pill").assertIsDisplayed()
        rule.onNodeWithTag("toolbar_tabs").assertIsDisplayed()
        rule.onNodeWithTag("toolbar_menu").assertIsDisplayed()
        rule.onNodeWithTag("toolbar_library").assertIsDisplayed()

        // Toggle theme on Start Page (Light -> Dark -> Light)
        rule.onNodeWithTag("start_theme_toggle").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("start_theme_toggle").performClick()
        rule.waitForIdle()

        // Address overlay
        rule.onNodeWithTag("address_pill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("address_input_field").assertIsDisplayed()
        rule.onNodeWithTag("address_cancel_button").performClick()
        rule.waitForIdle()

        // Tab grid
        rule.onNodeWithTag("toolbar_tabs").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("tab_grid_screen").assertIsDisplayed()
        rule.onNodeWithTag("tabs_private_toggle").assertIsDisplayed()
        rule.onNodeWithTag("tabs_done_button").performClick()
        rule.waitForIdle()

        // Library sheet
        rule.onNodeWithTag("toolbar_library").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("library_sheet").assertIsDisplayed()
        rule.onNodeWithTag("library_tab_reading_list").performClick()
        rule.onNodeWithTag("library_tab_history").performClick()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        // Page menu -> Settings (Light / Dark / System)
        rule.onNodeWithTag("toolbar_menu").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("page_menu_sheet").assertIsDisplayed()
        rule.onNodeWithTag("menu_settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings_sheet").assertIsDisplayed()
        rule.onNodeWithTag("settings_theme_light").assertIsDisplayed()
        rule.onNodeWithTag("settings_theme_dark").assertIsDisplayed()
        rule.onNodeWithTag("settings_theme_system").assertIsDisplayed()
    }
}
