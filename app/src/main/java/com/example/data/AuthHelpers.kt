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
import androidx.credentials.exceptions.GetCredentialException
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
import kotlinx.coroutines.Dispatchers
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
 * Generates a privacy-safe SHA-256 hash of ANDROID_ID for device tracking.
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
        runCatching { pendingResult.await() }
        if (auth.currentUser != null) {
            return
        }
    }
    val provider = OAuthProvider.newBuilder("google.com")
        .setScopes(listOf("email", "profile"))
        .addCustomParameter("prompt", "select_account")
        .build()
    auth.startActivityForSignInWithProvider(activity, provider).await()
}

fun launchGoogleOAuthWebSignIn(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    if (!ensureFirebaseReady(context)) {
        onAuthError("Firebase initialize nahi hua — app/google-services.json ke sath APK build karein.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Activity context nahi mila — app dubara kholein.")
        return
    }
    scope.launch(Dispatchers.Main) {
        try {
            signInWithGoogleOAuthProvider(activity)
            onAuthSuccess()
        } catch (e: FirebaseAuthException) {
            if (e.errorCode == "ERROR_WEB_CONTEXT_CANCELED") {
                Log.w("Auth", "Google OAuth web flow cancelled by user: ${e.message}")
                onAuthCancelled()
            } else {
                Log.e("Auth", "Firebase Google OAuth failed (${e.errorCode})", e)
                onAuthError(mapGoogleAuthErrorMessage(e))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google OAuth web sign-in failed", e)
            onAuthError(mapGoogleAuthErrorMessage(e))
        }
    }
}

fun checkPendingGoogleAuthResult(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
) {
    if (!ensureFirebaseReady(context)) return
    val pending = runCatching { Firebase.auth.pendingAuthResult }.getOrNull() ?: return
    scope.launch(Dispatchers.Main) {
        try {
            pending.await()
            if (Firebase.auth.currentUser != null) {
                onAuthSuccess()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            if (e.errorCode != "ERROR_WEB_CONTEXT_CANCELED") {
                onAuthError(mapGoogleAuthErrorMessage(e))
            }
        } catch (e: Exception) {
            onAuthError(mapGoogleAuthErrorMessage(e))
        }
    }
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

private fun mapGoogleAuthErrorMessage(e: Exception): String {
    return when (e) {
        is FirebaseNetworkException ->
            "Internet band hai ya slow hai — network check karke dobara Google Login karein."
        is FirebaseTooManyRequestsException ->
            "Bahut zyada login attempts ho gaye — thodi der baad try karein."
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Firebase Console me Google Sign-In enable nahi hai. Authentication -> Sign-in method me Google ON karein."
            "ERROR_UNAUTHORIZED_DOMAIN", "ERROR_INVALID_APP_CREDENTIAL", "ERROR_APP_NOT_AUTHORIZED" ->
                "Firebase project me app SHA-1 / Google Auth configuration mismatch hai (${e.errorCode})."
            else -> e.localizedMessage?.let { "$it (${e.errorCode})" }
                ?: "Google Sign-In fail hua (${e.errorCode})."
        }
        else -> e.localizedMessage ?: "Google Sign-In fail hua, dobara koshish karein."
    }
}

private fun isCredentialSheetConfigCancellation(e: GetCredentialCancellationException): Boolean {
    val msg = e.message.orEmpty()
    return msg.contains("cannot find", ignoreCase = true) ||
        msg.contains("developer", ignoreCase = true) ||
        msg.contains("not configured", ignoreCase = true) ||
        msg.contains("temporarily blocked", ignoreCase = true) ||
        msg.contains("no credential", ignoreCase = true)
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
        onAuthError("Firebase initialize nahi hua — app/google-services.json ke sath APK build karein.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Activity context nahi mila — app dubara kholein.")
        return
    }
    val clientId = resolveWebClientId(context)
    scope.launch(Dispatchers.Main) {
        try {
            if (clientId != null) {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val primaryRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val handled = try {
                    val cred = credentialManager.getCredential(activity, primaryRequest).credential
                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                        true
                    } else {
                        false
                    }
                } catch (e: GetCredentialCancellationException) {
                    if (isCredentialSheetConfigCancellation(e)) {
                        Log.w("Auth", "Primary CredentialManager cancelled due to config/cooldown (${e.message}); falling back to Google OAuth")
                        false
                    } else {
                        throw e
                    }
                } catch (e: GetCredentialException) {
                    Log.w("Auth", "Primary CredentialManager failed (${e::class.java.simpleName}: ${e.message}); trying GoogleIdOption")
                    try {
                        val fallbackOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(clientId)
                            .setAutoSelectEnabled(false)
                            .build()
                        val fallbackRequest = GetCredentialRequest.Builder()
                            .addCredentialOption(fallbackOption)
                            .build()
                        val cred = credentialManager.getCredential(activity, fallbackRequest).credential
                        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                            true
                        } else {
                            false
                        }
                    } catch (e2: GetCredentialCancellationException) {
                        if (isCredentialSheetConfigCancellation(e2)) {
                            Log.w("Auth", "Secondary CredentialManager cancelled due to config/cooldown (${e2.message}); falling back to Firebase Google OAuth")
                            false
                        } else {
                            throw e2
                        }
                    } catch (e2: GetCredentialException) {
                        Log.w("Auth", "Secondary CredentialManager failed (${e2::class.java.simpleName}: ${e2.message}); falling back to Firebase Google OAuth")
                        false
                    }
                }
                if (handled) {
                    onAuthSuccess()
                    return@launch
                }
            }
            signInWithGoogleOAuthProvider(activity)
            onAuthSuccess()
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}")
            onAuthCancelled()
        } catch (e: FirebaseAuthException) {
            if (e.errorCode == "ERROR_WEB_CONTEXT_CANCELED") {
                Log.w("Auth", "Google OAuth web flow cancelled by user: ${e.message}")
                onAuthCancelled()
            } else {
                Log.e("Auth", "Firebase Google Sign-In failed (${e.errorCode})", e)
                onAuthError(mapGoogleAuthErrorMessage(e))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapGoogleAuthErrorMessage(e))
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

internal fun mapPhoneAuthErrorMessage(e: Exception, fallback: String): String {
    return when (e) {
        is FirebaseAuthInvalidCredentialsException -> {
            val code = e.errorCode
            when (code) {
                "ERROR_INVALID_VERIFICATION_CODE", "ERROR_SESSION_EXPIRED" ->
                    "Galat ya purana OTP! Sahi 6-digit OTP daalein ya Dobara OTP bhejein."
                "ERROR_INVALID_PHONE_NUMBER" ->
                    "Mobile Number galat format me hai — sahi 10-digit number daalein."
                else ->
                    "Phone verification verify nahi ho paya ($code) — Firebase Console me SHA-1 / Play Integrity check karein."
            }
        }
        is FirebaseTooManyRequestsException ->
            "Aaj ki SMS OTP limit poori ho gayi hai! Thodi der baad try karein ya Google Sign-In use karein."
        is FirebaseNetworkException ->
            "Internet band hai ya slow hai — network check karke dobara try karein."
        is FirebaseAuthException -> {
            when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> {
                    val msg = e.localizedMessage.orEmpty()
                    if (msg.contains("region", ignoreCase = true) || msg.contains("SMS unable", ignoreCase = true)) {
                        "Firebase Console -> Authentication -> Settings -> SMS region policy me India (+91) allow karein (abhi SMS region disabled hai)."
                    } else {
                        "Firebase Console me Phone Sign-In abhi chalu nahi hai — Authentication -> Sign-in method me Phone ON karein."
                    }
                }
                "ERROR_BILLING_NOT_ENABLED" ->
                    "Firebase project par Phone SMS billing/Blaze enable nahi hai — Firebase Console check karein ya Test Phone Number add karein."
                "ERROR_QUOTA_EXCEEDED" ->
                    "Firebase SMS OTP quota poora ho gaya hai — thodi der baad try karein."
                "ERROR_CAPTCHA_CHECK_FAILED" ->
                    "Captcha verification fail hua — dobara OTP Bhejo dabayein."
                "ERROR_WEB_CONTEXT_CANCELED" ->
                    "OTP verification cancel hua — dobara OTP Bhejo dabayein."
                "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_APP_CREDENTIAL", "ERROR_MISSING_CLIENT_IDENTIFIER" ->
                    "Firebase me app SHA-1 / Play Integrity verify nahi hua (${e.errorCode}) — Firebase Console me SHA-1 jodein."
                else -> e.localizedMessage?.let { "$it (${e.errorCode})" } ?: fallback
            }
        }
        else -> e.localizedMessage ?: fallback
    }
}

internal fun formatE164Phone(rawPhone: String): String? {
    val trimmed = rawPhone.trim()
    val allDigits = trimmed.filter(Char::isDigit)
    if (trimmed.startsWith("+") && allDigits.length in 10..15) {
        return "+$allDigits"
    }
    val last10 = allDigits.takeLast(10)
    return if (last10.length == 10) "+91$last10" else null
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
    val e164Phone = formatE164Phone(rawPhone) ?: run {
        onError("Sahi 10-digit Mobile Number daalein.")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Activity context nahi mila — dobara koshish karein.")
        return
    }
    runCatching { Firebase.auth.useAppLanguage() }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch(Dispatchers.Main) {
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
            scope.launch(Dispatchers.Main) {
                onError(mapPhoneAuthErrorMessage(e, "OTP bhejne me dikkat aayi — mobile number aur Firebase Console check karein."))
            }
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken,
        ) {
            scope.launch(Dispatchers.Main) {
                onCodeSent(verificationId, token)
            }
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
    scope.launch(Dispatchers.Main) {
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
