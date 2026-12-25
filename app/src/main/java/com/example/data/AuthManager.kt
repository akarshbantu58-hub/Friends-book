package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean

private const val AUTH_TAG = "FriendsBookAuth"

private fun authErrorMessage(error: Throwable): String {
    val authError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseAuthException>()
        .firstOrNull()
    return when (error) {
        is FirebaseNetworkException -> "Network error. Check your internet connection and try again."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException -> "An account already exists with this email. Try logging in instead."
        is FirebaseAuthInvalidUserException -> "No active account was found for this email. Create an account first."
        is FirebaseAuthInvalidCredentialsException -> "The email or password is incorrect. Check your details and try again."
        else -> when (authError?.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists with this email. Try logging in instead."
            "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
            "ERROR_WEAK_PASSWORD" -> "Choose a stronger password with at least 6 characters."
            "ERROR_USER_NOT_FOUND", "ERROR_INVALID_LOGIN_CREDENTIALS" -> "Email or password is incorrect."
            "ERROR_OPERATION_NOT_ALLOWED" -> "Email/password sign-in is not enabled in Firebase Console yet."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a little and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your internet connection and try again."
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Friends Account could not complete this request. Please try again."
        }
    }
}

fun createFriendsAccount(
    email: String,
    password: String,
    username: String,
    scope: CoroutineScope,
    onSuccess: (FirebaseUser) -> Unit,
    onError: (String) -> Unit,
    inFlightGuard: AtomicBoolean
): Job? {
    val cleanEmail = email.trim()
    val cleanUsername = username.trim().removePrefix("@")
    if (!cleanEmail.contains("@") || cleanEmail.length > 254) {
        onError("Enter a valid email address.")
        return null
    }
    if (!cleanUsername.matches(Regex("[A-Za-z0-9._]{3,30}"))) {
        onError("Username must be 3–30 characters using letters, numbers, dots or underscores.")
        return null
    }
    if (password.length < 6) {
        onError("Password must contain at least 6 characters.")
        return null
    }
    if (!inFlightGuard.compareAndSet(false, true)) return null

    return scope.launch {
        try {
            val auth = Firebase.auth
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: auth.currentUser
                ?: throw IllegalStateException("Account was created but no user session was returned.")
            user.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanUsername)
                    .build()
            ).await()
            try {
                user.sendEmailVerification().await()
            } catch (verificationError: Exception) {
                Log.w(AUTH_TAG, "Account created, but verification email could not be sent.", verificationError)
            }
            Log.i(AUTH_TAG, "Friends Account created successfully.")
            onSuccess(user)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account registration failed.", error)
            onError(authErrorMessage(error))
        } finally {
            inFlightGuard.set(false)
        }
    }
}

fun signInToFriendsAccount(
    email: String,
    password: String,
    scope: CoroutineScope,
    onSuccess: (FirebaseUser) -> Unit,
    onError: (String) -> Unit,
    inFlightGuard: AtomicBoolean
): Job? {
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || cleanEmail.length > 254) {
        onError("Enter a valid email address.")
        return null
    }
    if (password.isBlank()) {
        onError("Enter your password.")
        return null
    }
    if (!inFlightGuard.compareAndSet(false, true)) return null

    return scope.launch {
        try {
            val auth = Firebase.auth
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: auth.currentUser
                ?: throw IllegalStateException("Login completed but no active session was returned.")
            Log.i(AUTH_TAG, "Friends Account login succeeded.")
            onSuccess(user)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account login failed.", error)
            onError(authErrorMessage(error))
        } finally {
            inFlightGuard.set(false)
        }
    }
}

fun sendFriendsPasswordReset(
    email: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
): Job? {
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || cleanEmail.length > 254) {
        onError("Enter your account email first.")
        return null
    }
    return scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account password reset request failed.", error)
            onError(authErrorMessage(error))
        }
    }
}

fun signOutFromFriendsBook(
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
    inFlightGuard: AtomicBoolean? = null
) {
    if (inFlightGuard != null && !inFlightGuard.compareAndSet(false, true)) return
    scope.launch {
        try {
            Firebase.auth.signOut()
            Log.i(AUTH_TAG, "Signed out from Friends Account.")
        } catch (error: Exception) {
            Log.w(AUTH_TAG, "Friends Account sign-out encountered an error.", error)
        } finally {
            inFlightGuard?.set(false)
            onSignOutComplete()
        }
    }
}
