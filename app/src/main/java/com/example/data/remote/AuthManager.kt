package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun getDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

/**
 * Silent auto sign-in using a single GetGoogleIdOption per request.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive Google Sign-In using a single GetSignInWithGoogleOption per request.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onAuthError("Google Sign-In configuration missing: add app/google-services.json to enable Google Sign-In.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}


enum class PasswordStrengthLevel(val label: String, val score: Float, val colorHex: Long) {
    EMPTY("Enter a password", 0f, 0xFF526074),
    WEAK("Weak", 0.25f, 0xFFFF304F),
    FAIR("Fair", 0.5f, 0xFFFFC928),
    GOOD("Good", 0.75f, 0xFF38BDF8),
    STRONG("Strong", 1f, 0xFF00D26A)
}

data class PasswordStrengthEvaluation(
    val level: PasswordStrengthLevel,
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecial: Boolean
)

fun evaluatePasswordStrength(password: String): PasswordStrengthEvaluation {
    if (password.isEmpty()) {
        return PasswordStrengthEvaluation(PasswordStrengthLevel.EMPTY, false, false, false, false, false)
    }
    val hasMinLength = password.length >= 8
    val hasUppercase = password.any { it.isUpperCase() }
    val hasLowercase = password.any { it.isLowerCase() }
    val hasDigit = password.any { it.isDigit() }
    val hasSpecial = password.any { !it.isLetterOrDigit() }
    val criteriaMet = listOf(hasMinLength, hasUppercase, hasLowercase, hasDigit, hasSpecial).count { it }
    val level = when {
        password.length < 6 || criteriaMet <= 1 -> PasswordStrengthLevel.WEAK
        criteriaMet == 2 -> PasswordStrengthLevel.FAIR
        criteriaMet in 3..4 -> PasswordStrengthLevel.GOOD
        else -> PasswordStrengthLevel.STRONG
    }
    return PasswordStrengthEvaluation(level, hasMinLength, hasUppercase, hasLowercase, hasDigit, hasSpecial)
}

fun normalizeAuthEmail(email: String): String =
    email.filterNot { it.isISOControl() || it == '\u200B' || it == '\uFEFF' || it == '\u00A0' }
        .trim()
        .lowercase()

fun isValidEmailAddress(email: String): Boolean {
    val clean = normalizeAuthEmail(email)
    return clean.isNotEmpty() && clean.length <= 160 && Patterns.EMAIL_ADDRESS.matcher(clean).matches()
}

fun resolveAuthProvider(user: FirebaseUser?): String {
    val providers = user?.providerData?.map { it.providerId }.orEmpty()
    return when {
        providers.any { it == GoogleAuthProvider.PROVIDER_ID } -> "GOOGLE"
        providers.any { it == "password" } -> "EMAIL_PASSWORD"
        else -> "GOOGLE"
    }
}

fun isEmailVerificationRequired(user: FirebaseUser?): Boolean {
    if (user == null) return false
    return resolveAuthProvider(user) == "EMAIL_PASSWORD" && !user.isEmailVerified
}

fun formatFirebaseAuthError(error: Throwable): String {
    val rawMsg = error.message.orEmpty()
    if (rawMsg.contains("operation is not allowed", ignoreCase = true) ||
        rawMsg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true)
    ) {
        return "Email/Password sign-in is disabled for this Firebase project. Tap \"Continue with Google\" above to sign in immediately, or enable Email/Password in Firebase Console → Authentication → Sign-in method."
    }
    if (rawMsg.contains("incorrect, malformed or has expired", ignoreCase = true) ||
        rawMsg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true)
    ) {
        return "Incorrect email or password. If you're new, tap \"Create Account\" below. If you originally signed up with Google, tap \"Continue with Google\" instead — or use \"Forgot password?\" to reset."
    }
    return when (error) {
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters with letters and numbers."
        is FirebaseAuthInvalidCredentialsException -> when (error.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            else -> "Incorrect email or password. If you're new, tap \"Create Account\" below. If you originally signed up with Google, tap \"Continue with Google\" instead — or use \"Forgot password?\" to reset."
        }
        is FirebaseAuthUserCollisionException -> "An account already exists with this email address. Try signing in instead."
        is FirebaseAuthInvalidUserException -> "No account found with this email address, or the account has been disabled."
        is FirebaseAuthException -> when (error.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" -> "Email/Password sign-in is disabled for this Firebase project. Tap \"Continue with Google\" above to sign in immediately, or enable Email/Password in Firebase Console → Authentication → Sign-in method."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many requests right now. Please wait a couple of minutes before trying again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Please check your internet connection."
            "ERROR_USER_DISABLED" -> "This account has been disabled. Contact SG Football support."
            else -> error.localizedMessage ?: "Authentication failed. Please try again."
        }
        else -> error.localizedMessage ?: "Authentication failed. Please try again."
    }
}

data class EmailRegistrationResult(
    val user: FirebaseUser,
    val verificationSent: Boolean,
    val verificationError: String? = null
)

suspend fun signInWithEmailAccount(email: String, password: String): Result<FirebaseUser> {
    val cleanEmail = normalizeAuthEmail(email)
    if (!isValidEmailAddress(cleanEmail)) {
        return Result.failure(IllegalArgumentException("Please enter a valid email address."))
    }
    if (password.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please enter your password."))
    }
    return try {
        val result = Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Sign in failed. Please try again."))
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email sign-in failed: ${e.message}")
        Result.failure(IllegalStateException(formatFirebaseAuthError(e)))
    }
}

suspend fun registerWithEmailAccount(
    fullName: String,
    email: String,
    password: String
): Result<EmailRegistrationResult> {
    val cleanName = fullName.trim()
    val cleanEmail = normalizeAuthEmail(email)
    if (cleanName.length < 2) {
        return Result.failure(IllegalArgumentException("Please enter your full name."))
    }
    if (!isValidEmailAddress(cleanEmail)) {
        return Result.failure(IllegalArgumentException("Please enter a valid email address."))
    }
    if (password.length < 8) {
        return Result.failure(IllegalArgumentException("Password must be at least 8 characters long."))
    }
    return try {
        val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Registration failed. Please try again."))
        try {
            val profileUpdates = userProfileChangeRequest { displayName = cleanName.take(80) }
            user.updateProfile(profileUpdates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Could not update Firebase displayName: ${e.message}")
        }
        var sent = false
        var sendError: String? = null
        try {
            Firebase.auth.useAppLanguage()
            user.sendEmailVerification().await()
            sent = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            sendError = formatFirebaseAuthError(e)
            Log.w("Auth", "Could not send verification email immediately: ${e.message}", e)
        }
        Result.success(EmailRegistrationResult(user = user, verificationSent = sent, verificationError = sendError))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email registration failed: ${e.message}")
        Result.failure(IllegalStateException(formatFirebaseAuthError(e)))
    }
}

suspend fun resendEmailVerification(): Result<Unit> {
    val user = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Please sign in first to resend the verification email."))
    return try {
        Firebase.auth.useAppLanguage()
        user.sendEmailVerification().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Resend verification failed: ${e.message}", e)
        Result.failure(IllegalStateException(formatFirebaseAuthError(e)))
    }
}

suspend fun reloadAuthenticatedUser(): Result<FirebaseUser?> {
    val user = Firebase.auth.currentUser ?: return Result.success(null)
    return try {
        user.reload().await()
        Result.success(Firebase.auth.currentUser)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "User reload failed: ${e.message}")
        Result.failure(IllegalStateException(formatFirebaseAuthError(e)))
    }
}

suspend fun sendPasswordResetLink(email: String): Result<Unit> {
    val cleanEmail = normalizeAuthEmail(email)
    if (!isValidEmailAddress(cleanEmail)) {
        return Result.failure(IllegalArgumentException("Please enter a valid registered email address."))
    }
    return try {
        Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Password reset failed: ${e.message}")
        Result.failure(IllegalStateException(formatFirebaseAuthError(e)))
    }
}

suspend fun updateAuthDisplayName(fullName: String): Result<Unit> {
    val user = Firebase.auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    val clean = fullName.trim().take(80)
    if (clean.length < 2) return Result.failure(IllegalArgumentException("Please enter your full name."))
    return try {
        user.updateProfile(userProfileChangeRequest { displayName = clean }).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(formatFirebaseAuthError(e)))
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
