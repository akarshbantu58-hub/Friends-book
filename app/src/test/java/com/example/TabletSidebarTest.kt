package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

import androidx.compose.ui.test.onAllNodesWithTag
import org.junit.After

@RunWith(RobolectricTestRunner::class)
class TabletSidebarTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterGuestModeIfNeeded() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("skip_sign_in_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("skip_sign_in_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    @After
    fun exitGuestModeIfActive() {
        if (composeRule.onAllNodesWithTag("tablet_sidebar").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("nav_profile").performClick()
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithTag("exit_guest_mode_button").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag("exit_guest_mode_button").performScrollTo().performClick()
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w1024dp-h768dp-mdpi")
    fun landscapeTablet_displaysExpandedSidebarWithTopBrandAndVerticallyCenteredNav() {
        enterGuestModeIfNeeded()

        val sidebar = composeRule.onNodeWithTag("tablet_sidebar").assertIsDisplayed()
        val brand = composeRule.onNodeWithTag("tablet_sidebar_brand").assertIsDisplayed()
        val centerNav = composeRule.onNodeWithTag("tablet_sidebar_center_nav").assertIsDisplayed()
        val indicator = composeRule.onNodeWithTag("tablet_active_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("tablet_sidebar_footer").assertIsDisplayed()

        val sidebarBounds = sidebar.getUnclippedBoundsInRoot()
        val brandBounds = brand.getUnclippedBoundsInRoot()
        val navBounds = centerNav.getUnclippedBoundsInRoot()
        val indicatorBounds = indicator.getUnclippedBoundsInRoot()

        val sidebarHeight = (sidebarBounds.bottom - sidebarBounds.top).value
        val sidebarCenterY = (sidebarBounds.top.value + sidebarBounds.bottom.value) / 2f
        val navCenterY = (navBounds.top.value + navBounds.bottom.value) / 2f
        val sidebarWidth = (sidebarBounds.right - sidebarBounds.left).value

        assertTrue("Expanded tablet sidebar should be wide (~236dp), got $sidebarWidth", sidebarWidth >= 200f)
        assertTrue(
            "Brand header (${brandBounds.bottom}) must stay above nav (${navBounds.top})",
            brandBounds.bottom < navBounds.top
        )
        assertTrue(
            "Nav center ($navCenterY) must be vertically centered in sidebar ($sidebarCenterY ± ${sidebarHeight * 0.1f})",
            abs(navCenterY - sidebarCenterY) <= sidebarHeight * 0.1f
        )
        assertTrue(
            "Active indicator must lie inside the centered nav area",
            indicatorBounds.top.value >= navBounds.top.value - 1f &&
                indicatorBounds.bottom.value <= navBounds.bottom.value + 1f
        )

        // Clicking Explore & Reels tabs navigates cleanly
        composeRule.onNodeWithTag("nav_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reels").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Log in with your Friends Account to watch, like, comment on, and share live vertical reels.").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w800dp-h1280dp-mdpi")
    fun portraitTablet_displaysCompactSidebarWithVerticallyCenteredNav() {
        enterGuestModeIfNeeded()

        val sidebar = composeRule.onNodeWithTag("tablet_sidebar").assertIsDisplayed()
        val brand = composeRule.onNodeWithTag("tablet_sidebar_brand").assertIsDisplayed()
        val centerNav = composeRule.onNodeWithTag("tablet_sidebar_center_nav").assertIsDisplayed()
        composeRule.onNodeWithTag("tablet_active_indicator").assertIsDisplayed()

        val sidebarBounds = sidebar.getUnclippedBoundsInRoot()
        val brandBounds = brand.getUnclippedBoundsInRoot()
        val navBounds = centerNav.getUnclippedBoundsInRoot()

        val sidebarHeight = (sidebarBounds.bottom - sidebarBounds.top).value
        val sidebarCenterY = (sidebarBounds.top.value + sidebarBounds.bottom.value) / 2f
        val navCenterY = (navBounds.top.value + navBounds.bottom.value) / 2f

        assertTrue(
            "Brand header (${brandBounds.bottom}) must stay above nav (${navBounds.top})",
            brandBounds.bottom < navBounds.top
        )
        assertTrue(
            "Portrait tablet nav center ($navCenterY) must be vertically centered in sidebar ($sidebarCenterY)",
            abs(navCenterY - sidebarCenterY) <= sidebarHeight * 0.1f
        )
    }
}
