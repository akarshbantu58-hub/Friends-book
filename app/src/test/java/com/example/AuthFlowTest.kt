package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.example.data.findActivity
import com.example.data.isLikelyConfigCancellation
import com.example.data.mapAuthException
import com.example.data.mapCancellationMessage
import com.example.data.onGoogleSignInClicked
import com.example.data.signInWithGoogleIdToken
import com.example.data.signOutFromFriendsBook
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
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
    fun firebaseConfigResources_matchPackageAndWebClientId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.aistudio.friendsbook.vrmkqp", context.packageName)

        val webClientId = context.getString(R.string.default_web_client_id).trim()
        assertTrue(
            "Expected default_web_client_id to be a valid Google OAuth Web Client ID",
            webClientId.endsWith(".apps.googleusercontent.com")
        )
        assertTrue(context.getString(R.string.google_app_id).isNotBlank())
        assertEquals("gen-lang-client-0407823988", context.getString(R.string.project_id))
        assertTrue(FirebaseApp.getApps(context).isNotEmpty())
        assertNotNull(Firebase.auth)
    }

    @Test
    fun cancellationClassification_distinguishesConfigErrorsAndNeverStaysSilent() {
        assertTrue(isLikelyConfigCancellation("[28444] Developer console is not set up correctly."))
        assertTrue(isLikelyConfigCancellation("SHA-1 fingerprint mismatch"))
        assertTrue(isLikelyConfigCancellation("ApiException: 10: DEVELOPER_ERROR"))
        assertFalse(isLikelyConfigCancellation("activity is cancelled by the user."))
        assertFalse(isLikelyConfigCancellation(null))

        val configMessage = mapCancellationMessage("[28444] Developer console is not set up correctly.")
        assertTrue(configMessage.contains("SHA-1", ignoreCase = true))
        val userCancelMessage = mapCancellationMessage("activity is cancelled by the user.")
        assertTrue(userCancelMessage.isNotBlank())
    }

    @Test
    fun mapAuthException_providesActionableMessagesForCommonFailures() {
        assertTrue(
            mapAuthException(FirebaseNetworkException("offline"))
                .contains("network", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "bad token"))
                .contains("invalid or expired", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "disabled"))
                .contains("disabled", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "disabled"))
                .contains("not enabled", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(FirebaseAuthException("ERROR_APP_NOT_AUTHORIZED", "unauthorized"))
                .contains("not authorized", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(FirebaseAuthException("ERROR_TOO_MANY_REQUESTS", "throttled"))
                .contains("too many", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(GoogleIdTokenParsingException(IllegalStateException("bad bundle")))
                .contains("parse", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(NoCredentialException("none"))
                .contains("no google account", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(GetCredentialInterruptedException("interrupted"))
                .contains("interrupted", ignoreCase = true)
        )
        assertTrue(
            mapAuthException(GetCredentialUnsupportedException("unsupported"))
                .contains("not supported", ignoreCase = true)
        )
    }

    @Test
    fun signInWithGoogleIdToken_rejectsBlankToken() = runTest {
        val result = signInWithGoogleIdToken("   ", Firebase.auth)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertNull(Firebase.auth.currentUser)
    }

    @Test
    fun onGoogleSignInClicked_handlesUnavailableCredentialManagerAndGuardsDuplicateCalls() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(context.findActivity())

        var errorMsg: String? = null
        val job = onGoogleSignInClicked(
            context = context,
            credentialManager = null,
            scope = this,
            onAuthSuccess = { error("Should not succeed with null CredentialManager") },
            onAuthError = { errorMsg = it }
        )
        assertNull(job)
        assertNotNull(errorMsg)
        assertTrue(errorMsg!!.contains("unavailable", ignoreCase = true))

        val guard = AtomicBoolean(true)
        var activityError: String? = null
        val skipped = onGoogleSignInClicked(
            context = composeRule.activity,
            credentialManager = null,
            scope = this,
            onAuthSuccess = { },
            onAuthError = { activityError = it },
            inFlightGuard = guard
        )
        assertNull(skipped)
        assertNotNull(activityError)
    }

    @Test
    fun signOutFromFriendsBook_completesCleanlyAndRespectsInFlightGuard() = runTest {
        val guard = AtomicBoolean(false)
        var completed = 0
        signOutFromFriendsBook(
            credentialManager = null,
            scope = this,
            onSignOutComplete = { completed += 1 },
            inFlightGuard = guard
        )
        signOutFromFriendsBook(
            credentialManager = null,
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
    fun authScreen_displaysContinueWithGoogleAndSkipGuestButton() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FriendsBook").assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Google").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("skip_sign_in_button").performScrollTo().assertIsDisplayed()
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

        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        assertNull(Firebase.auth.currentUser)
    }
}
