package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val AUTH_TAG = "FriendsBookAuth"
private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val USERNAME_REGEX = Regex("^[a-z0-9._]{3,30}$")

data class FriendsAccountRegistrationResult(
    val user: FirebaseUser,
    val username: String,
    val verificationEmailSent: Boolean
)

internal fun normalizeFriendsUsername(raw: String): String =
    raw.trim().removePrefix("@").lowercase(Locale.ROOT)

internal fun validateFriendsEmail(email: String): String? {
    val clean = email.trim()
    return when {
        clean.isBlank() -> "Enter your email address."
        clean.length > 254 || !EMAIL_REGEX.matches(clean) -> "Enter a valid email address."
        else -> null
    }
}

internal fun validateFriendsUsername(username: String): String? {
    val clean = normalizeFriendsUsername(username)
    return when {
        clean.isBlank() -> "Choose a username."
        clean.length < 3 || clean.length > 30 -> "Username must be 3–30 characters."
        !USERNAME_REGEX.matches(clean) -> "Use only lowercase letters, numbers, dots, or underscores."
        else -> null
    }
}

internal fun validateFriendsPassword(password: String, confirmPassword: String? = null): String? =
    when {
        password.isBlank() -> "Enter your password."
        password.length < 6 -> "Password must contain at least 6 characters."
        confirmPassword != null && password != confirmPassword -> "Passwords do not match."
        else -> null
    }

internal fun authErrorMessage(error: Throwable): String {
    val authError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseAuthException>()
        .firstOrNull()
    return when (error) {
        is FirebaseNetworkException -> "Network error. Check your internet connection and try again."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException -> "An account already exists with this email. Try logging in instead."
        is FirebaseAuthInvalidUserException -> "No active account was found for this email. Create an account first."
        is FirebaseAuthRecentLoginRequiredException -> "Please enter your current password to confirm this action."
        is FirebaseAuthInvalidCredentialsException -> "The email or password is incorrect. Check your details and try again."
        else -> when (authError?.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists with this email. Try logging in instead."
            "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
            "ERROR_WEAK_PASSWORD" -> "Choose a stronger password with at least 6 characters."
            "ERROR_USER_NOT_FOUND", "ERROR_INVALID_LOGIN_CREDENTIALS", "ERROR_WRONG_PASSWORD" ->
                "Email or password is incorrect."
            "ERROR_REQUIRES_RECENT_LOGIN" -> "Please enter your current password to confirm this action."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/password sign-in is not enabled in Firebase Console yet."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a little and try again."
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "Network error. Check your internet connection and try again."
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
    onSuccess: (FriendsAccountRegistrationResult) -> Unit,
    onError: (String) -> Unit,
    inFlightGuard: AtomicBoolean,
    confirmPassword: String? = null,
    firestore: FirebaseFirestore? = null
): Job? {
    val cleanEmail = email.trim()
    val cleanUsername = normalizeFriendsUsername(username)

    validateFriendsUsername(cleanUsername)?.let {
        onError(it)
        return null
    }
    validateFriendsEmail(cleanEmail)?.let {
        onError(it)
        return null
    }
    validateFriendsPassword(password, confirmPassword)?.let {
        onError(it)
        return null
    }
    if (!inFlightGuard.compareAndSet(false, true)) return null

    return scope.launch {
        var createdUser: FirebaseUser? = null
        try {
            val auth = Firebase.auth
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: auth.currentUser
                ?: throw IllegalStateException("Account was created but no user session was returned.")
            createdUser = user

            if (firestore != null) {
                val usernameRef = firestore.collection("usernames").document(cleanUsername)
                val existing = usernameRef.get().await()
                if (existing.exists() && existing.getString("userId") != user.uid) {
                    runCatching { user.delete().await() }
                    runCatching { auth.signOut() }
                    createdUser = null
                    onError("That username is already taken. Choose another username.")
                    return@launch
                }
                if (!existing.exists()) {
                    try {
                        usernameRef.set(
                            mapOf(
                                "userId" to user.uid,
                                "username" to cleanUsername,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (reserveError: Exception) {
                        Log.w(AUTH_TAG, "Username reservation conflict or error.", reserveError)
                        runCatching { user.delete().await() }
                        runCatching { auth.signOut() }
                        createdUser = null
                        onError("That username is already taken or unavailable. Try another.")
                        return@launch
                    }
                }
            }

            user.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanUsername)
                    .build()
            ).await()

            val verificationSent = try {
                user.sendEmailVerification().await()
                true
            } catch (verificationError: Exception) {
                Log.w(AUTH_TAG, "Account created, but verification email could not be sent.", verificationError)
                false
            }

            Log.i(AUTH_TAG, "Friends Account created successfully (verificationSent=$verificationSent).")
            onSuccess(
                FriendsAccountRegistrationResult(
                    user = user,
                    username = cleanUsername,
                    verificationEmailSent = verificationSent
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account registration failed.", error)
            if (createdUser != null && error !is FirebaseAuthUserCollisionException) {
                runCatching { createdUser?.delete()?.await() }
                runCatching { Firebase.auth.signOut() }
            }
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
    validateFriendsEmail(cleanEmail)?.let {
        onError(it)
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
    onError: (String) -> Unit,
    inFlightGuard: AtomicBoolean? = null
): Job? {
    val cleanEmail = email.trim()
    validateFriendsEmail(cleanEmail)?.let {
        onError(it.replace("your email address", "your account email first"))
        return null
    }
    if (inFlightGuard != null && !inFlightGuard.compareAndSet(false, true)) return null
    return scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            Log.i(AUTH_TAG, "Password reset email requested.")
            onSuccess()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account password reset request failed.", error)
            onError(authErrorMessage(error))
        } finally {
            inFlightGuard?.set(false)
        }
    }
}

suspend fun resendFriendsVerificationEmail(): Result<Unit> = runCatching {
    val user = Firebase.auth.currentUser
        ?: throw IllegalStateException("No active Friends Account session.")
    user.sendEmailVerification().await()
    Unit
}.fold(
    onSuccess = { Result.success(Unit) },
    onFailure = { err ->
        if (err is CancellationException) throw err
        Log.w(AUTH_TAG, "Resend verification email failed.", err)
        Result.failure(IllegalStateException(authErrorMessage(err)))
    }
)

suspend fun reloadFriendsAccount(): Result<Boolean> = runCatching {
    val user = Firebase.auth.currentUser
        ?: throw IllegalStateException("No active Friends Account session.")
    user.reload().await()
    Firebase.auth.currentUser?.isEmailVerified ?: false
}.fold(
    onSuccess = { Result.success(it) },
    onFailure = { err ->
        if (err is CancellationException) throw err
        Log.w(AUTH_TAG, "Account reload failed.", err)
        Result.failure(IllegalStateException(authErrorMessage(err)))
    }
)

fun deleteFriendsAccount(
    password: String,
    scope: CoroutineScope,
    deleteUserData: suspend (uid: String) -> Unit,
    onDeleted: () -> Unit,
    onError: (String) -> Unit,
    inFlightGuard: AtomicBoolean
): Job? {
    if (password.isBlank()) {
        onError("Enter your current password to delete your account.")
        return null
    }
    if (!inFlightGuard.compareAndSet(false, true)) return null
    return scope.launch {
        try {
            val auth = Firebase.auth
            val user = auth.currentUser
                ?: throw IllegalStateException("No active Friends Account session.")
            val email = user.email?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("This account does not have an email address linked.")
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            val uid = user.uid
            deleteUserData(uid)
            user.delete().await()
            auth.signOut()
            Log.i(AUTH_TAG, "Friends Account deleted successfully.")
            onDeleted()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account deletion failed.", error)
            onError(authErrorMessage(error))
        } finally {
            inFlightGuard.set(false)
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
