package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.authErrorMessageForCode
import com.example.data.createFriendsAccount
import com.example.data.deleteFriendsAccount
import com.example.data.normalizeFriendsEmail
import com.example.data.normalizeFriendsUsername
import com.example.data.reloadFriendsAccount
import com.example.data.resendFriendsVerificationEmail
import com.example.data.sendFriendsPasswordReset
import com.example.data.signInToFriendsAccount
import com.example.data.signOutFromFriendsBook
import com.example.data.validateFriendsEmail
import com.example.data.validateFriendsPassword
import com.example.data.validateFriendsUsername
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
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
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
    fun friendsAccountScreen_displaysEmailPasswordForgotAndGuestWithoutGoogle() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FriendsBook").assertIsDisplayed()
        composeRule.onNodeWithText("Email address").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Password").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("friends_forgot_password_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Log in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("friends_auth_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("skip_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Developed by Akarsh").assertIsDisplayed()
        composeRule.onAllNodesWithText("Google", substring = true, ignoreCase = true)
            .assertCountEquals(0)
    }

    @Test
    fun createAccountSwitch_displaysUsernameConfirmPasswordAndCreateButton() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("friends_auth_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("friends_username_field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("friends_confirm_password_field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Create Friends Account").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun pureValidators_enforceEmailUsernameAndPasswordRules() {
        assertEquals("alice.photo", normalizeFriendsUsername(" @Alice.Photo "))
        assertEquals("alice@example.com", normalizeFriendsEmail(" \u200Balice@example.com\uFEFF "))
        assertNull(validateFriendsEmail("alice@example.com"))
        assertNull(validateFriendsEmail("\u00A0alice@example.com\u200B"))
        assertNotNull(validateFriendsEmail("not-an-email"))
        assertNotNull(validateFriendsEmail("   "))

        assertNull(validateFriendsUsername("alice.photo_1"))
        assertNotNull(validateFriendsUsername("ab"))
        assertNotNull(validateFriendsUsername("bad name!"))

        assertNull(validateFriendsPassword("secret123", "secret123"))
        assertNotNull(validateFriendsPassword("12345", "12345"))
        assertNotNull(validateFriendsPassword("secret123", "different"))
    }

    @Test
    fun accountInputValidation_rejectsInvalidInputsWithoutStartingNetworkRequest() = runTest {
        var createError: String? = null
        val createGuard = AtomicBoolean(false)
        val createJob = createFriendsAccount(
            email = "not-an-email",
            password = "validPassword123",
            username = "friends_user",
            scope = this,
            onSuccess = { error("Invalid email must not create an account") },
            onError = { createError = it },
            inFlightGuard = createGuard,
            confirmPassword = "validPassword123"
        )
        assertNull(createJob)
        assertNotNull(createError)
        assertTrue(createError!!.contains("email", ignoreCase = true))
        assertFalse(createGuard.get())

        var mismatchError: String? = null
        val mismatchJob = createFriendsAccount(
            email = "alice@example.com",
            password = "validPassword123",
            username = "alice.photo",
            scope = this,
            onSuccess = { error("Mismatched passwords must not create an account") },
            onError = { mismatchError = it },
            inFlightGuard = AtomicBoolean(false),
            confirmPassword = "otherPassword456"
        )
        assertNull(mismatchJob)
        assertNotNull(mismatchError)
        assertTrue(mismatchError!!.contains("match", ignoreCase = true))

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

        var resetError: String? = null
        val resetGuard = AtomicBoolean(false)
        val resetJob = sendFriendsPasswordReset(
            email = "bad",
            scope = this,
            onSuccess = { error("Invalid email must not request reset") },
            onError = { resetError = it },
            inFlightGuard = resetGuard
        )
        assertNull(resetJob)
        assertNotNull(resetError)
        assertFalse(resetGuard.get())

        var deleteError: String? = null
        val deleteGuard = AtomicBoolean(false)
        val deleteJob = deleteFriendsAccount(
            password = "",
            scope = this,
            deleteUserData = { error("Must not delete data without password") },
            onDeleted = { error("Must not delete account without password") },
            onError = { deleteError = it },
            inFlightGuard = deleteGuard
        )
        assertNull(deleteJob)
        assertNotNull(deleteError)
        assertTrue(deleteError!!.contains("password", ignoreCase = true))
        assertFalse(deleteGuard.get())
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
    fun skipSignIn_entersGuestModeUsesFriendsAccountCopyAndExitsToAuth() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skip_sign_in_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNull(Firebase.auth.currentUser)
        composeRule.onNodeWithTag("guest_mode_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Browsing as Guest").assertIsDisplayed()
        composeRule.onAllNodesWithText("Google", substring = true, ignoreCase = true)
            .assertCountEquals(0)

        composeRule.onNodeWithTag("nav_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_search_input").assertIsDisplayed()
        composeRule.onAllNodesWithText("Google", substring = true, ignoreCase = true)
            .assertCountEquals(0)

        composeRule.onNodeWithTag("nav_reels").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Log in with your Friends Account to watch, like, comment on, and share live vertical reels.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Google", substring = true, ignoreCase = true)
            .assertCountEquals(0)

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_profile_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Google", substring = true, ignoreCase = true)
            .assertCountEquals(0)
        composeRule.onNodeWithTag("exit_guest_mode_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Email address").performScrollTo().assertIsDisplayed()
        assertNull(Firebase.auth.currentUser)
    }

    @Test
    fun verificationErrorMapping_returnsActionableMessages() {
        assertTrue(authErrorMessageForCode("ERROR_OPERATION_NOT_ALLOWED").contains("Firebase Console", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_TOO_MANY_REQUESTS").contains("Spam", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_INVALID_RECIPIENT_EMAIL").contains("deliver", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_UNAUTHORIZED_DOMAIN").contains("Authorized domains", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_QUOTA_EXCEEDED").contains("quota", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_CAPTCHA_CHECK_FAILED").contains("App Check", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_APP_NOT_AUTHORIZED").contains("SHA", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_CONFIGURATION_NOT_FOUND").contains("Email/Password", ignoreCase = true))
        assertTrue(authErrorMessageForCode("ERROR_INVALID_LOGIN_CREDENTIALS").contains("ERROR_INVALID_LOGIN_CREDENTIALS"))
        assertTrue(authErrorMessageForCode("ERROR_INVALID_LOGIN_CREDENTIALS").contains("Forgot password", ignoreCase = true))
        assertTrue(authErrorMessageForCode("API_KEY_ANDROID_APP_BLOCKED").contains("API key", ignoreCase = true))
        assertTrue(authErrorMessageForCode(null, "Firebase App Check token is invalid").contains("App Check", ignoreCase = true))
    }

    @Test
    fun verificationActions_failCleanlyWithoutActiveUser() = runTest {
        Firebase.auth.signOut()
        val resendResult = resendFriendsVerificationEmail()
        assertTrue(resendResult.isFailure)
        assertTrue(resendResult.exceptionOrNull()?.message.orEmpty().contains("session", ignoreCase = true))

        val reloadResult = reloadFriendsAccount()
        assertTrue(reloadResult.isFailure)
        assertTrue(reloadResult.exceptionOrNull()?.message.orEmpty().contains("session", ignoreCase = true))
    }
}
