package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.createFriendsAccount
import com.example.data.signInToFriendsAccount
import com.example.data.signOutFromFriendsBook
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AuthFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun firebaseConfigResources_matchFriendsBookPackageAndProject() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.aistudio.friendsbook.vrmkqp", context.packageName)
        assertEquals("gen-lang-client-0407823988", context.getString(R.string.project_id))
        assertTrue(context.getString(R.string.google_app_id).isNotBlank())
        assertTrue(FirebaseApp.getApps(context).isNotEmpty())
        assertNotNull(Firebase.auth)
    }

    @Test
    fun friendsAccountScreen_displaysEmailPasswordAndGuestOptions() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FriendsBook").assertIsDisplayed()
        composeRule.onNodeWithText("Email address").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Password").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Log in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("friends_auth_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("skip_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun createAccountSwitch_displaysUsernameAndCreateButton() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("friends_auth_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("friends_username_field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Create Friends Account").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun accountInputValidation_rejectsInvalidEmailWithoutStartingNetworkRequest() = runTest {
        var createError: String? = null
        val createGuard = AtomicBoolean(false)
        val createJob = createFriendsAccount(
            email = "not-an-email",
            password = "validPassword123",
            username = "friends_user",
            scope = this,
            onSuccess = { error("Invalid email must not create an account") },
            onError = { createError = it },
            inFlightGuard = createGuard
        )
        assertNull(createJob)
        assertNotNull(createError)
        assertTrue(createError!!.contains("email", ignoreCase = true))
        assertFalse(createGuard.get())

        var loginError: String? = null
        val loginGuard = AtomicBoolean(false)
        val loginJob = signInToFriendsAccount(
            email = "invalid",
            password = "password123",
            scope = this,
            onSuccess = { error("Invalid email must not sign in") },
            onError = { loginError = it },
            inFlightGuard = loginGuard
        )
        assertNull(loginJob)
        assertNotNull(loginError)
        assertTrue(loginError!!.contains("email", ignoreCase = true))
        assertFalse(loginGuard.get())
    }

    @Test
    fun signOutFromFriendsBook_completesAndReleasesGuard() = runTest {
        val guard = AtomicBoolean(false)
        var completed = 0
        signOutFromFriendsBook(
            scope = this,
            onSignOutComplete = { completed += 1 },
            inFlightGuard = guard
        )
        testScheduler.advanceUntilIdle()
        assertEquals(1, completed)
        assertFalse(guard.get())
        assertNull(Firebase.auth.currentUser)
    }

    @Test
    fun skipSignIn_entersGuestModeAllowsTabNavigationAndExitsToAuth() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skip_sign_in_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNull(Firebase.auth.currentUser)
        composeRule.onNodeWithTag("guest_mode_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Browsing as Guest").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reels").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reels").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_profile_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("exit_guest_mode_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Email address").performScrollTo().assertIsDisplayed()
        assertNull(Firebase.auth.currentUser)
    }
}
