package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

private const val AUTH_TAG = "FriendsBookAuth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun isLikelyConfigCancellation(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    val lower = message.lowercase()
    return lower.contains("28444") ||
        lower.contains("developer console") ||
        lower.contains("developer_error") ||
        lower.contains("not set up") ||
        lower.contains("sha-1") ||
        lower.contains("sha1") ||
        lower.contains("certificate") ||
        lower.contains("fingerprint") ||
        lower.contains("misconfig") ||
        lower.contains("package name") ||
        lower.contains("reauth") ||
        lower.contains("10:")
}

internal fun mapCancellationMessage(message: String?): String =
    if (isLikelyConfigCancellation(message)) {
        "Google Sign-In was rejected by Google Play Services. Confirm this APK's SHA-1 fingerprint and Web Client ID are registered in Firebase Console."
    } else {
        "Sign-in was cancelled. Select a Google account to continue. If this keeps happening right after selecting an account, confirm this APK's signing SHA-1 is registered in Firebase Console."
    }

internal fun mapAuthException(error: Throwable): String = when (error) {
    is FirebaseNetworkException ->
        "Network error during sign-in. Check your internet connection and try again."
    is FirebaseAuthInvalidCredentialsException ->
        "Google sign-in token is invalid or expired. Please try again."
    is FirebaseAuthInvalidUserException ->
        "This Google account is disabled or no longer available."
    is FirebaseAuthException -> when (error.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Google Sign-In is not enabled in Firebase Console. Enable Google under Authentication > Sign-in method."
        "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_API_KEY" ->
            "This app build is not authorized with Firebase. Verify google-services.json and your signing SHA-1 fingerprint."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error during sign-in. Check your internet connection and try again."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many sign-in attempts. Please wait a moment and try again."
        "ERROR_USER_DISABLED" ->
            "This account has been disabled."
        else ->
            "Firebase authentication failed (${error.errorCode}). Please try again."
    }
    is GoogleIdTokenParsingException ->
        "Unable to parse the Google account token. Please try selecting your account again."
    is GetCredentialInterruptedException ->
        "Google Sign-In was interrupted. Please try again."
    is GetCredentialUnsupportedException ->
        "Google Sign-In is not supported on this device."
    is NoCredentialException ->
        "No Google account found on this device. Add one in Settings and try again."
    is GetCredentialException -> {
        if (isLikelyConfigCancellation(error.message)) {
            "Google Sign-In configuration error. Confirm this APK's SHA-1 fingerprint and Web Client ID are registered in Firebase Console."
        } else {
            error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Google Sign-In is currently unavailable. Please try again."
        }
    }
    is IllegalArgumentException, is IllegalStateException ->
        error.message?.takeIf { it.isNotBlank() }
            ?: "Sign-in could not be completed. Please try again."
    else ->
        error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Sign-in failed. Please try again."
}

internal suspend fun signInWithGoogleIdToken(
    idToken: String,
    auth: FirebaseAuth
): Result<FirebaseUser> {
    if (idToken.isBlank()) {
        return Result.failure(
            IllegalArgumentException("Google returned an empty sign-in token. Please try again.")
        )
    }
    return try {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = auth.signInWithCredential(credential).await()
        val user = authResult.user ?: auth.currentUser
        if (user == null) {
            Log.e(AUTH_TAG, "Firebase signInWithCredential completed without returning a user.")
            Result.failure(
                IllegalStateException("Sign-in succeeded but no active user session was created. Please try again.")
            )
        } else {
            Log.i(AUTH_TAG, "Firebase Google Sign-In succeeded.")
            Result.success(user)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        Log.e(AUTH_TAG, "Firebase authentication failed: errorCode=${e.errorCode}", e)
        Result.failure(e)
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Firebase authentication failed: ${e::class.java.simpleName}", e)
        Result.failure(e)
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onUnauthenticated: () -> Unit,
    onAutoSignInStarted: () -> Unit = {},
    inFlightGuard: AtomicBoolean? = null
): Job? {
    val auth = try {
        Firebase.auth
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "FirebaseAuth unavailable during auto sign-in check: ${e.message}")
        onUnauthenticated()
        return null
    }
    val existingUser = auth.currentUser
    if (existingUser != null) {
        Log.i(AUTH_TAG, "Restored existing authenticated Firebase session.")
        onAuthSuccess(existingUser)
        return null
    }
    if (credentialManager == null) {
        onUnauthenticated()
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    if (activity.isFinishing || activity.isDestroyed) {
        onUnauthenticated()
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        Log.w(AUTH_TAG, "default_web_client_id missing; skipping auto sign-in.")
        onUnauthenticated()
        return null
    }
    if (clientId.isEmpty()) {
        Log.w(AUTH_TAG, "default_web_client_id blank; skipping auto sign-in.")
        onUnauthenticated()
        return null
    }
    val request = try {
        // Exactly one credential option per GetCredentialRequest for API 36 responsiveness.
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Could not build auto sign-in request: ${e.message}")
        onUnauthenticated()
        return null
    }
    if (inFlightGuard != null && !inFlightGuard.compareAndSet(false, true)) {
        return null
    }
    return scope.launch {
        try {
            if (activity.isFinishing || activity.isDestroyed) {
                onUnauthenticated()
                return@launch
            }
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                onAutoSignInStarted()
                signInWithGoogleIdToken(idToken, auth)
                    .onSuccess { user -> onAuthSuccess(user) }
                    .onFailure { error ->
                        Log.w(AUTH_TAG, "Silent auto sign-in Firebase exchange failed: ${mapAuthException(error)}")
                        onUnauthenticated()
                    }
            } else {
                Log.w(AUTH_TAG, "Silent auto sign-in returned unexpected credential type: ${cred.type}")
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Silent auto sign-in cancelled or dismissed: type=${e.type}, message=${e.message}", e)
            onUnauthenticated()
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(AUTH_TAG, "Silent auto sign-in could not parse ID token.", e)
            onUnauthenticated()
        } catch (e: GetCredentialException) {
            Log.w(AUTH_TAG, "Silent auto sign-in skipped: type=${e.type}, message=${e.message}")
            onUnauthenticated()
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Silent auto sign-in failed: ${e::class.java.simpleName}")
            onUnauthenticated()
        } catch (e: LinkageError) {
            Log.e(AUTH_TAG, "Credential Manager linkage error during auto sign-in", e)
            onUnauthenticated()
        } finally {
            inFlightGuard?.set(false)
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: (String) -> Unit = {},
    inFlightGuard: AtomicBoolean? = null
): Job? {
    val auth = try {
        Firebase.auth
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "FirebaseAuth unavailable during interactive sign-in", e)
        onAuthError("Authentication service is unavailable. Please restart the app.")
        return null
    }
    val existingUser = auth.currentUser
    if (existingUser != null) {
        onAuthSuccess(existingUser)
        return null
    }
    if (credentialManager == null) {
        onAuthError("Google Sign-In is unavailable on this device.")
        return null
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return null
    }
    if (activity.isFinishing || activity.isDestroyed) {
        onAuthError("Unable to launch Google Sign-In while the screen is closing.")
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        Log.e(AUTH_TAG, "default_web_client_id resource not found.")
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return null
    }
    if (clientId.isEmpty()) {
        Log.e(AUTH_TAG, "default_web_client_id resource is empty.")
        onAuthError("Google Sign-In is not configured in this build. Add app/google-services.json and rebuild.")
        return null
    }
    if (!clientId.endsWith(".apps.googleusercontent.com")) {
        Log.w(AUTH_TAG, "default_web_client_id does not look like a Google OAuth Web Client ID.")
    }
    val request = try {
        // Exactly one credential option per GetCredentialRequest for API 36 responsiveness.
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Failed to build Google Sign-In request", e)
        onAuthError(mapAuthException(e))
        return null
    }
    if (inFlightGuard != null && !inFlightGuard.compareAndSet(false, true)) {
        Log.d(AUTH_TAG, "Ignoring duplicate sign-in tap while request is already in flight.")
        return null
    }
    return scope.launch {
        try {
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                Log.e(AUTH_TAG, "Unexpected credential type returned: ${cred.type}")
                onAuthError("Google returned an unexpected credential type (${cred.type}). Please try again.")
                return@launch
            }
            val googleCredential = GoogleIdTokenCredential.createFrom(cred.data)
            Log.d(AUTH_TAG, "Google ID token received; authenticating with Firebase.")
            signInWithGoogleIdToken(googleCredential.idToken, auth)
                .onSuccess { user -> onAuthSuccess(user) }
                .onFailure { error -> onAuthError(mapAuthException(error)) }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: type=${e.type}, message=${e.message}", e)
            onAuthCancelled(mapCancellationMessage(e.message))
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google account credential available: ${e.message}", e)
            onAuthError(mapAuthException(e))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(AUTH_TAG, "Failed to parse Google ID token credential", e)
            onAuthError(mapAuthException(e))
        } catch (e: GetCredentialException) {
            Log.e(AUTH_TAG, "Credential Manager error: type=${e.type}, message=${e.message}", e)
            onAuthError(mapAuthException(e))
        } catch (e: CancellationException) {
            // Rethrow so LeftCompositionCancellationException on AuthScreen unmount never logs as failure.
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed: ${e::class.java.simpleName}", e)
            onAuthError(mapAuthException(e))
        } catch (e: LinkageError) {
            Log.e(AUTH_TAG, "Credential Manager linkage error during sign-in", e)
            onAuthError("Google Sign-In services are unavailable on this device.")
        } finally {
            inFlightGuard?.set(false)
        }
    }
}

fun signOutFromFriendsBook(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
    inFlightGuard: AtomicBoolean? = null
) {
    if (inFlightGuard != null && !inFlightGuard.compareAndSet(false, true)) {
        return
    }
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } catch (e: LinkageError) {
                Log.w(AUTH_TAG, "Credential Manager unavailable during sign-out: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                    Log.i(AUTH_TAG, "Signed out from Firebase.")
                } catch (e: Exception) {
                    Log.w(AUTH_TAG, "Firebase sign-out failed: ${e.message}")
                }
                inFlightGuard?.set(false)
                onSignOutComplete()
            }
        }
    }
}
