package com.example.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun formatLoggedInAccountLabel(user: FirebaseUser?): String {
    if (user == null) return ""
    val email = user.email?.trim().orEmpty()
    val name = user.displayName?.trim().orEmpty()
    return when {
        email.isNotBlank() -> email
        name.isNotBlank() -> name
        else -> "Google Account"
    }
}

fun computeSha256Hash(prefix: String, rawValue: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest("$prefix$rawValue".toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
}

/**
 * Generates a privacy-safe SHA-256 hash of ANDROID_ID for device tracking.
 */
@SuppressLint("HardwareIds")
fun computeDeviceHash(context: Context): String {
    val rawId = Settings.Secure.getString(
        context.applicationContext.contentResolver,
        Settings.Secure.ANDROID_ID,
    ) ?: "fallback-device-id"
    return computeSha256Hash("vdpk:", rawId)
}

fun isFirebaseAppConfigured(context: Context): Boolean = ensureFirebaseReady(context)

private fun ensureFirebaseReady(context: Context): Boolean =
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context) != null
        } else {
            true
        }
    } catch (_: Exception) {
        false
    }

/**
 * Attempts silent Google Sign-In on startup for previously authorized accounts.
 * Uses a single GetGoogleIdOption per GetCredentialRequest for API 36 stability.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (!ensureFirebaseReady(context)) {
        onUnauthenticated()
        return
    }
    if (runCatching { Firebase.auth.currentUser }.getOrNull() != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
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
 * Interactive Google Sign-In via Jetpack Credential Manager.
 * Uses a single GetSignInWithGoogleOption per GetCredentialRequest for API 36 stability.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    if (!ensureFirebaseReady(context)) {
        onAuthError("Verified Account login abhi tayyar nahi hai — sahi app config ke sath build karein.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Google login abhi shuru nahi ho paya. Dobara koshish karein.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google login configuration nahi mili (default_web_client_id missing).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                if (authResult.user == null || Firebase.auth.currentUser == null) {
                    onAuthError("Google login server par verify nahi hua. Dobara koshish karein.")
                } else {
                    onAuthSuccess()
                }
            } else {
                onAuthError("Google account se login nahi ho paya. Dobara koshish karein.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            val rawMsg = e.localizedMessage.orEmpty()
            val friendlyMsg = when {
                rawMsg.contains("network", ignoreCase = true) || rawMsg.contains("UNAVAILABLE", ignoreCase = true) ->
                    "Internet ya server se connection nahi hua. Network check karke dobara login karein."
                rawMsg.contains("10") || rawMsg.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                    "Google login config match nahi hui (SHA-1 / OAuth config). Sahi APK ya Firebase settings check karein."
                rawMsg.contains("NoCredential", ignoreCase = true) ->
                    "Is phone me koi Google account add nahi hai. Pehle phone me Google account add karein."
                rawMsg.isNotBlank() ->
                    "Google login fail hua: $rawMsg"
                else ->
                    "Google login fail hua. Dobara koshish karein."
            }
            onAuthError(friendlyMsg)
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: (suspend () -> Unit)? = null,
    onComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                runCatching { onBeforeSignOut?.invoke() }
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onComplete()
            }
        }
    }
}
