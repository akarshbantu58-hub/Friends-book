package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LaunchCrashTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesAndDisplaysAuthScreen() {
        composeRule.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertTrue("Expected FirebaseApp to be initialized", FirebaseApp.getApps(context).isNotEmpty())
        assertNotNull(FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round))

        composeRule.onNodeWithText("Email address").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Log in").performScrollTo().assertIsDisplayed()
    }
}
