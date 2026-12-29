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
    val verificationEmailSent: Boolean,
    val verificationError: String? = null
)

internal fun normalizeFriendsUsername(raw: String): String =
    raw.trim().removePrefix("@").lowercase(Locale.ROOT)

internal fun normalizeFriendsEmail(raw: String): String =
    raw.replace(Regex("[\\u200B-\\u200D\\uFEFF\\u00A0]"), "").trim()

internal fun validateFriendsEmail(email: String): String? {
    val clean = normalizeFriendsEmail(email)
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

internal fun extractAuthErrorCode(error: Throwable): String? =
    generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseAuthException>()
        .firstOrNull()
        ?.errorCode

internal fun authErrorMessageForCode(code: String?, fallback: String? = null): String {
    val normalizedFallback = fallback?.trim().orEmpty()
    val base = when (code) {
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists with this email. Try logging in instead."
        "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
        "ERROR_MISSING_EMAIL" -> "This account is missing an email address."
        "ERROR_INVALID_RECIPIENT_EMAIL" ->
            "Firebase couldn't deliver the email to this address. Check for typos and try again."
        "ERROR_INVALID_SENDER" ->
            "Email sender configuration is invalid in Firebase Console (Authentication → Templates)."
        "ERROR_WEAK_PASSWORD" -> "Choose a stronger password with at least 6 characters."
        "ERROR_USER_NOT_FOUND",
        "ERROR_INVALID_LOGIN_CREDENTIALS",
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_PASSWORD" ->
            "Email or password is incorrect. If you haven't set a password for this email yet, tap Forgot password? or Create an account."
        "ERROR_USER_DISABLED" -> "This Friends Account has been disabled. Contact support."
        "ERROR_USER_TOKEN_EXPIRED", "ERROR_INVALID_USER_TOKEN" ->
            "Your session expired. Log out and log back in, then try again."
        "ERROR_REQUIRES_RECENT_LOGIN" -> "Please enter your current password to confirm this action."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is disabled in Firebase Console for project gen-lang-client-0407823988. Open Authentication → Sign-in method → Email/Password, turn it ON, and click Save."
        "ERROR_CONFIGURATION_NOT_FOUND", "CONFIGURATION_NOT_FOUND" ->
            "Firebase Authentication is not configured yet in Firebase Console for project gen-lang-client-0407823988. Open Authentication → Sign-in method → Email/Password, turn it ON, and click Save."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many requests. Wait a few minutes, check your Spam/Junk folder, and try again."
        "ERROR_QUOTA_EXCEEDED" ->
            "Firebase email sending quota exceeded for today. Try again later or check your Firebase Console quota."
        "ERROR_UNAUTHORIZED_DOMAIN", "ERROR_UNAUTHORIZED_CONTINUE_URI" ->
            "This app's verification domain is not authorized in Firebase Console (Authentication → Settings → Authorized domains)."
        "ERROR_INVALID_CONTINUE_URI", "ERROR_MISSING_CONTINUE_URI" ->
            "The email verification link configuration is invalid in Firebase Console."
        "ERROR_CAPTCHA_CHECK_FAILED",
        "ERROR_MISSING_RECAPTCHA_TOKEN",
        "ERROR_INVALID_RECAPTCHA_TOKEN",
        "ERROR_MISSING_RECAPTCHA_VERSION",
        "ERROR_INVALID_RECAPTCHA_ACTION" ->
            "Security verification (reCAPTCHA / App Check) failed. Verify Firebase App Check settings and try again."
        "ERROR_APP_NOT_AUTHORIZED" ->
            "This app build is not authorized for Firebase Authentication. Check package name and SHA fingerprints in Firebase Console."
        "ERROR_INVALID_API_KEY", "API_KEY_INVALID", "API_KEY_ANDROID_APP_BLOCKED" ->
            "Firebase rejected this app's API key. Check your Cloud Console API key restrictions and signing SHA-1."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error. Check your internet connection and try again."
        "ERROR_INTERNAL_ERROR" ->
            "Firebase Authentication returned an internal error. Check Email/Password and App Check settings, then try again."
        else -> {
            val lower = normalizedFallback.lowercase(Locale.ROOT)
            when {
                "configuration_not_found" in lower ->
                    "Firebase Authentication is not configured yet in Firebase Console. Enable Authentication → Sign-in method → Email/Password."
                "api_key" in lower && ("blocked" in lower || "invalid" in lower || "expired" in lower) ->
                    "Firebase rejected this app's API key. Check your Cloud Console API key restrictions and signing SHA-1."
                "app check" in lower ->
                    "Firebase App Check rejected this request. Check App Check enforcement and debug/reCAPTCHA setup in Firebase Console."
                "recaptcha" in lower || "captcha" in lower ->
                    "Security verification (reCAPTCHA) failed. Verify Firebase App Check settings and try again."
                "too many requests" in lower || "unusual activity" in lower ->
                    "Too many requests. Wait a few minutes, check your Spam/Junk folder, and try again."
                "quota" in lower ->
                    "Firebase email sending quota exceeded for today. Try again later or check your Firebase Console quota."
                "operation_not_allowed" in lower || "sign-in provider is disabled" in lower ->
                    "Email/Password sign-in is disabled in Firebase Console for project gen-lang-client-0407823988. Open Authentication → Sign-in method → Email/Password, turn it ON, and click Save."
                "network" in lower ->
                    "Network error. Check your internet connection and try again."
                normalizedFallback.isNotBlank() -> normalizedFallback
                else -> "Friends Account could not complete this request. Please try again."
            }
        }
    }
    return if (!code.isNullOrBlank() && !base.contains(code)) "$base ($code)" else base
}

internal fun authErrorMessage(error: Throwable): String {
    val authCode = extractAuthErrorCode(error)
    return when (error) {
        is FirebaseNetworkException -> "Network error. Check your internet connection and try again."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException -> "An account already exists with this email. Try logging in instead."
        is FirebaseAuthInvalidUserException -> {
            if (authCode == "ERROR_USER_DISABLED" || authCode == "ERROR_USER_TOKEN_EXPIRED" || authCode == "ERROR_INVALID_USER_TOKEN") {
                authErrorMessageForCode(authCode, error.localizedMessage)
            } else {
                val suffix = authCode?.let { " ($it)" }.orEmpty()
                "No active account was found for this email. Create an account first.$suffix"
            }
        }
        is FirebaseAuthRecentLoginRequiredException -> "Please enter your current password to confirm this action."
        is FirebaseAuthInvalidCredentialsException -> authErrorMessageForCode(authCode, error.localizedMessage)
        else -> authErrorMessageForCode(authCode, error.localizedMessage)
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
    val cleanEmail = normalizeFriendsEmail(email)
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
                val existing = try {
                    usernameRef.get().await()
                } catch (lookupError: Exception) {
                    if (lookupError is CancellationException) throw lookupError
                    Log.w(AUTH_TAG, "Username availability check failed during registration.", lookupError)
                    runCatching { user.delete().await() }
                    runCatching { auth.signOut() }
                    createdUser = null
                    onError("Account setup could not reach the database to reserve @$cleanUsername. Check your connection or App Check settings and try again.")
                    return@launch
                }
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
                        if (reserveError is CancellationException) throw reserveError
                        Log.w(AUTH_TAG, "Username reservation conflict or error.", reserveError)
                        runCatching { user.delete().await() }
                        runCatching { auth.signOut() }
                        createdUser = null
                        onError("Could not reserve @$cleanUsername (already taken or database denied write). Try another username.")
                        return@launch
                    }
                }
            }

            user.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanUsername)
                    .build()
            ).await()

            var verificationErrorMessage: String? = null
            val verificationSent = if (user.email.isNullOrBlank()) {
                verificationErrorMessage = "No email address is attached to this account."
                false
            } else {
                try {
                    user.sendEmailVerification().await()
                    true
                } catch (verificationError: Exception) {
                    if (verificationError is CancellationException) throw verificationError
                    val errorCode = extractAuthErrorCode(verificationError) ?: "unknown"
                    Log.w(
                        AUTH_TAG,
                        "Account created, but verification email could not be sent (code=$errorCode).",
                        verificationError
                    )
                    verificationErrorMessage = authErrorMessage(verificationError)
                    false
                }
            }

            Log.i(AUTH_TAG, "Friends Account created successfully (verificationSent=$verificationSent).")
            onSuccess(
                FriendsAccountRegistrationResult(
                    user = user,
                    username = cleanUsername,
                    verificationEmailSent = verificationSent,
                    verificationError = verificationErrorMessage
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val errorCode = extractAuthErrorCode(error) ?: "unknown"
            Log.e(AUTH_TAG, "Friends Account registration failed (code=$errorCode).", error)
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
    val cleanEmail = normalizeFriendsEmail(email)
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
            val errorCode = extractAuthErrorCode(error) ?: "unknown"
            Log.e(AUTH_TAG, "Friends Account login failed (code=$errorCode).", error)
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
    val cleanEmail = normalizeFriendsEmail(email)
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
            val errorCode = extractAuthErrorCode(error) ?: "unknown"
            Log.e(AUTH_TAG, "Friends Account password reset request failed (code=$errorCode).", error)
            onError(authErrorMessage(error))
        } finally {
            inFlightGuard?.set(false)
        }
    }
}

suspend fun resendFriendsVerificationEmail(): Result<Unit> = runCatching {
    val user = Firebase.auth.currentUser
        ?: throw IllegalStateException("No active Friends Account session.")
    if (user.email.isNullOrBlank()) {
        throw IllegalStateException("This account does not have an email address linked.")
    }
    user.sendEmailVerification().await()
    Unit
}.fold(
    onSuccess = {
        Log.i(AUTH_TAG, "Verification email resent successfully.")
        Result.success(Unit)
    },
    onFailure = { err ->
        if (err is CancellationException) throw err
        val errorCode = extractAuthErrorCode(err) ?: "unknown"
        Log.w(AUTH_TAG, "Resend verification email failed (code=$errorCode).", err)
        Result.failure(IllegalStateException(authErrorMessage(err)))
    }
)

suspend fun reloadFriendsAccount(): Result<Boolean> = runCatching {
    val user = Firebase.auth.currentUser
        ?: throw IllegalStateException("No active Friends Account session.")
    user.reload().await()
    val refreshedUser = Firebase.auth.currentUser
    val verified = refreshedUser?.isEmailVerified == true
    if (verified) {
        runCatching {
            refreshedUser.getIdToken(true).await()
        }.onFailure { tokenError ->
            if (tokenError is CancellationException) throw tokenError
            Log.w(
                AUTH_TAG,
                "Email is verified, but ID token refresh failed (code=${extractAuthErrorCode(tokenError) ?: "unknown"}).",
                tokenError
            )
        }
    }
    verified
}.fold(
    onSuccess = { Result.success(it) },
    onFailure = { err ->
        if (err is CancellationException) throw err
        val errorCode = extractAuthErrorCode(err) ?: "unknown"
        Log.w(AUTH_TAG, "Account reload failed (code=$errorCode).", err)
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

fun changeFriendsPassword(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    inFlightGuard: AtomicBoolean
): Job? {
    if (currentPassword.isBlank()) {
        onError("Enter your current password.")
        return null
    }
    validateFriendsPassword(newPassword, confirmPassword)?.let {
        onError(it)
        return null
    }
    if (currentPassword == newPassword) {
        onError("New password must be different from your current password.")
        return null
    }
    if (!inFlightGuard.compareAndSet(false, true)) return null
    return scope.launch {
        try {
            val user = Firebase.auth.currentUser
                ?: throw IllegalStateException("No active Friends Account session.")
            val email = user.email?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("This account does not have an email address linked.")
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Log.i(AUTH_TAG, "Friends Account password updated successfully.")
            onSuccess()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(AUTH_TAG, "Friends Account password change failed.", error)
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
