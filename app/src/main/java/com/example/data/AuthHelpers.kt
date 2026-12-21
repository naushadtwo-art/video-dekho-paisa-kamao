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
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun formatLoggedInAccountLabel(user: FirebaseUser?): String {
    if (user == null) return ""
    val phone = user.phoneNumber?.trim().orEmpty()
    val email = user.email?.trim().orEmpty()
    return when {
        phone.isNotBlank() && email.isNotBlank() -> "Phone: $phone • $email"
        phone.isNotBlank() -> "Phone OTP: $phone"
        email.isNotBlank() -> "Google: $email"
        else -> "Verified Account"
    }
}

/**
 * Generates a privacy-safe SHA-256 hash of ANDROID_ID used for server-side
 * one-account-per-phone enforcement.
 */
@SuppressLint("HardwareIds")
fun computeDeviceHash(context: Context): String {
    val rawId = Settings.Secure.getString(
        context.applicationContext.contentResolver,
        Settings.Secure.ANDROID_ID,
    ) ?: "fallback-device-id"
    val digest = MessageDigest.getInstance("SHA-256").digest("vdpk:$rawId".toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
}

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

@SuppressLint("DiscouragedApi")
private fun resolveWebClientId(context: Context): String? =
    try {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) {
            null
        } else {
            context.getString(resId)
                .trim()
                .takeIf { it.isNotBlank() && !it.startsWith("123456789012-") }
        }
    } catch (_: Exception) {
        null
    }

private suspend fun signInWithGoogleOAuthProvider(activity: Activity) {
    val auth = Firebase.auth
    val pendingResult = auth.pendingAuthResult
    if (pendingResult != null) {
        pendingResult.await()
        return
    }
    val provider = OAuthProvider.newBuilder("google.com")
        .addCustomParameter("prompt", "select_account")
        .build()
    auth.startActivityForSignInWithProvider(activity, provider).await()
}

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
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    if (!ensureFirebaseReady(context)) {
        onAuthError("Firebase initialize nahi hua — app/google-services.json ke sath build karein.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Activity context nahi mila — dobara koshish karein.")
        return
    }
    val clientId = resolveWebClientId(context)
    scope.launch {
        try {
            if (clientId != null) {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                try {
                    val cred = credentialManager.getCredential(activity, request).credential
                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                        onAuthSuccess()
                        return@launch
                    } else {
                        onAuthError("Unexpected credential type mila.")
                        return@launch
                    }
                } catch (e: NoCredentialException) {
                    Log.w("Auth", "Credential Manager unavailable or no matching credential; falling back to Firebase Google OAuth: ${e.message}")
                    signInWithGoogleOAuthProvider(activity)
                    onAuthSuccess()
                    return@launch
                }
            } else {
                signInWithGoogleOAuthProvider(activity)
                onAuthSuccess()
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: FirebaseAuthException) {
            if (e.errorCode == "ERROR_WEB_CONTEXT_CANCELED") {
                Log.w("Auth", "Google OAuth web flow cancelled by user: ${e.message}")
                onAuthCancelled()
            } else {
                Log.e("Auth", "Firebase Google Sign-In failed (${e.errorCode})", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In fail hua, dobara koshish karein.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In fail hua, dobara koshish karein.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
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

private fun mapPhoneAuthErrorMessage(e: Exception, fallback: String): String {
    return when (e) {
        is FirebaseAuthInvalidCredentialsException -> {
            val code = e.errorCode
            if (code == "ERROR_INVALID_VERIFICATION_CODE" || code == "ERROR_SESSION_EXPIRED") {
                "Galat ya purana OTP! Sahi 6-digit OTP daalein ya Dobara OTP bhejein."
            } else {
                "Galat Mobile Number ya Firebase app verification! Number check karein."
            }
        }
        is FirebaseTooManyRequestsException ->
            "Aaj ki SMS OTP limit poori ho gayi hai! Thodi der baad try karein ya Google Sign-In use karein."
        is FirebaseNetworkException ->
            "Internet band hai ya slow hai — network check karke dobara try karein."
        is FirebaseAuthException -> {
            when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Firebase Console me Phone Sign-In abhi chalu nahi hai — Phone Auth enable karein ya Google Login karein."
                "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_APP_CREDENTIAL", "ERROR_MISSING_CLIENT_IDENTIFIER" ->
                    "Firebase me SHA-1 / Play Integrity check fail hua — google-services.json check karein."
                else -> e.localizedMessage ?: fallback
            }
        }
        else -> e.localizedMessage ?: fallback
    }
}

fun sendPhoneOtp(
    context: Context,
    rawPhone: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    if (!ensureFirebaseReady(context)) {
        onError("Firebase initialize nahi hua — app/google-services.json ke sath build karein.")
        return
    }
    val digits = rawPhone.filter(Char::isDigit).takeLast(10)
    if (digits.length != 10) {
        onError("Sahi 10-digit Mobile Number daalein.")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Activity context nahi mila — dobara koshish karein.")
        return
    }
    val e164Phone = "+91$digits"
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("Auth", "Phone auto-verification failed", e)
                    onError(mapPhoneAuthErrorMessage(e, "OTP verification fail hua."))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("Auth", "Phone OTP send failed", e)
            onError(mapPhoneAuthErrorMessage(e, "OTP bhejne me dikkat aayi — mobile number check karein."))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken,
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "Phone OTP setup failed", e)
        onError(mapPhoneAuthErrorMessage(e, "OTP start karne me dikkat aayi — google-services.json check karein."))
    }
}

fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanCode = smsCode.filter(Char::isDigit)
    if (cleanCode.length != 6) {
        onError("Sahi 6-digit OTP daalein.")
        return
    }
    if (verificationId.isBlank()) {
        onError("Pehle OTP Bhejo dabayein.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Phone OTP sign-in failed", e)
            onError(mapPhoneAuthErrorMessage(e, "Galat OTP! Dobara check karke daalein."))
        }
    }
}
