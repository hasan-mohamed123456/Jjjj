package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? = try {
    val pm = context.packageManager
    val pkg = context.packageName
    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        info.signingInfo?.apkContentsSigners
    } else {
        pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
    }
    val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { "%02X".format(it) }
} catch (_: Exception) {
    null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job? {
    val isFirebaseReady = try {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    } catch (_: Exception) {
        false
    }
    if (!isFirebaseReady) {
        onUnauthenticated()
        return null
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    return scope.launch {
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
    onAuthCancelled: (String?) -> Unit = {},
    pendingAutoSignInJob: Job? = null
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر فتح نافذة تسجيل الدخول من هذا السياق")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("إعدادات تسجيل الدخول عبر Google غير مكتملة")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            pendingAutoSignInJob?.cancelAndJoin()
            val cred = try {
                credentialManager.getCredential(activity, request).credential
            } catch (noCred: NoCredentialException) {
                Log.w("Auth", "GetSignInWithGoogleOption returned NoCredentialException; trying GetGoogleIdOption fallback", noCred)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير متوقع")
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.message.orEmpty()
            val sha1 = getAppSigningSha1(context)
            Log.w("Auth", "Google Sign-In cancelled or dismissed: $detail (sha1=$sha1)", e)
            when {
                detail.contains("28444") || detail.contains("28436") || detail.contains("developer", ignoreCase = true) || detail.contains("[10]") -> {
                    val shaNote = if (!sha1.isNullOrBlank()) "\nبصمة هذه النسخة SHA-1:\n$sha1" else ""
                    onAuthError("بصمة التوقيع SHA-1 أو إعدادات OAuth في هذه النسخة غير مطابقة لإعدادات Firebase ($detail).$shaNote")
                }
                detail.contains("blocked", ignoreCase = true) -> {
                    onAuthError("تم إيقاف نافذة تسجيل الدخول مؤقتاً بسبب تكرار المحاولات الفاشلة. انتظر بضع دقائق أو امسح بيانات خدمات Google Play ثم أعد المحاولة.")
                }
                else -> {
                    val diag = buildString {
                        if (detail.isNotBlank()) append("التفاصيل: $detail")
                        if (!sha1.isNullOrBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("SHA-1: $sha1")
                        }
                    }.ifBlank { null }
                    onAuthCancelled(diag)
                }
            }
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available on device: ${e.message}", e)
            onAuthError("لا يوجد حساب Google مسجّل على هذا الجهاز أو خدمات Google Play غير مفعّلة.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            val sha1 = getAppSigningSha1(context)
            Log.e("Auth", "Google Sign-In GetCredentialException (${e.type}): ${e.message}", e)
            val detail = listOfNotNull(e.message?.takeIf { it.isNotBlank() }, sha1?.let { "SHA-1: $it" })
                .joinToString("\n")
            onAuthError(if (detail.isNotBlank()) "تعذر تسجيل الدخول عبر Google:\n$detail" else "فشل تسجيل الدخول عبر Google")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "فشل تسجيل الدخول عبر Google")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeAuthSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeAuthSignOut()
            } catch (e: Exception) {
                Log.w("Auth", "Pre-signout cleanup warning: ${e.message}")
            }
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

sealed interface PhoneVerificationResult {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken?
    ) : PhoneVerificationResult

    data class AutoVerified(val credential: PhoneAuthCredential) : PhoneVerificationResult

    data class Error(val message: String) : PhoneVerificationResult
}

fun normalizePhoneToE164(countryCode: String, rawPhone: String): String {
    val latinDigits = buildString {
        rawPhone.trim().forEach { ch ->
            val mapped = when (ch) {
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                else -> ch
            }
            append(mapped)
        }
    }.replace(Regex("[\\s\\-()]+"), "")

    if (latinDigits.startsWith("+")) {
        val cleaned = "+" + latinDigits.drop(1).filter { it.isDigit() }
        return cleaned
    }
    if (latinDigits.startsWith("00")) {
        val cleaned = "+" + latinDigits.drop(2).filter { it.isDigit() }
        return cleaned
    }
    val codeDigits = countryCode.filter { it.isDigit() }
    val localDigits = latinDigits.filter { it.isDigit() }.trimStart('0')
    return if (codeDigits.isNotEmpty() && localDigits.isNotEmpty()) {
        "+$codeDigits$localDigits"
    } else {
        ""
    }
}

fun isValidE164Phone(phone: String): Boolean =
    Regex("^\\+[1-9][0-9]{7,14}$").matches(phone)

suspend fun requestPhoneOtp(
    context: Context,
    e164PhoneNumber: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null
): PhoneVerificationResult {
    val activity = context.findActivity()
        ?: return PhoneVerificationResult.Error("تعذر بدء التحقق من الهاتف من هذا السياق")
    if (!isValidE164Phone(e164PhoneNumber)) {
        return PhoneVerificationResult.Error("أدخل رقم هاتف صحيحاً مع رمز الدولة (مثال: +9647701234567)")
    }

    return suspendCancellableCoroutine { cont ->
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                if (cont.isActive) {
                    cont.resume(PhoneVerificationResult.AutoVerified(credential))
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w("AuthPhone", "Phone verification failed: ${e.message}", e)
                if (cont.isActive) {
                    cont.resume(PhoneVerificationResult.Error(mapPhoneAuthError(e)))
                }
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                if (cont.isActive) {
                    cont.resume(PhoneVerificationResult.CodeSent(verificationId, token))
                }
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164PhoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            if (cont.isActive) {
                cont.resume(PhoneVerificationResult.Error(mapPhoneAuthError(e)))
            }
        }
    }
}

suspend fun verifyPhoneOtp(verificationId: String, smsCode: String): Result<Unit> {
    val cleanCode = smsCode.trim()
    if (cleanCode.length < 6) {
        return Result.failure(IllegalArgumentException("أدخل رمز التحقق المكوّن من 6 أرقام"))
    }
    return try {
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
        Firebase.auth.signInWithCredential(credential).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(mapPhoneAuthError(e), e))
    }
}

suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): Result<Unit> {
    return try {
        Firebase.auth.signInWithCredential(credential).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(mapPhoneAuthError(e), e))
    }
}

private fun mapPhoneAuthError(e: Exception): String {
    if (e is FirebaseTooManyRequestsException) {
        return "تم تجاوز الحد المسموح لطلبات التحقق مؤقتاً. انتظر قليلاً ثم أعد المحاولة."
    }
    val authCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMsg = e.message.orEmpty()
    return when {
        authCode == "ERROR_OPERATION_NOT_ALLOWED" || rawMsg.contains("operation-not-allowed", ignoreCase = true) ->
            "تسجيل الدخول عبر رقم الهاتف غير مفعّل في Firebase. فعّل خيار (Phone) من Firebase Console → Authentication → Sign-in method."
        authCode == "ERROR_INVALID_PHONE_NUMBER" ->
            "رقم الهاتف غير صالح. تأكد من اختيار رمز الدولة الصحيح."
        authCode == "ERROR_INVALID_VERIFICATION_CODE" ->
            "رمز التحقق غير صحيح، يرجى التأكد وإعادة المحاولة."
        authCode == "ERROR_SESSION_EXPIRED" ->
            "انتهت صلاحية رمز التحقق. اطلب إرسال رمز جديد."
        authCode == "ERROR_CAPTCHA_CHECK_FAILED" || rawMsg.contains("MISSING_CLIENT_IDENTIFIER", ignoreCase = true) ->
            "تعذر إتمام التحقق الأمني من الجهاز. تأكد من اتصال الإنترنت وتحديث خدمات Google Play."
        else -> e.localizedMessage ?: "تعذر التحقق من رقم الهاتف"
    }
}
