package com.example.ui.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.PhoneVerificationResult
import com.example.auth.attemptAutoSignIn
import com.example.auth.isValidE164Phone
import com.example.auth.normalizePhoneToE164
import com.example.auth.onGoogleSignInClicked
import com.example.auth.requestPhoneOtp
import com.example.auth.signInWithPhoneCredential
import com.example.auth.verifyPhoneOtp
import com.example.data.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.compressAvatarToBase64
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private val CommonCountryCodes = listOf(
    "+964" to "العراق (+964)",
    "+966" to "السعودية (+966)",
    "+971" to "الإمارات (+971)",
    "+20" to "مصر (+20)",
    "+962" to "الأردن (+962)",
    "+965" to "الكويت (+965)",
    "+974" to "قطر (+974)",
    "+212" to "المغرب (+212)",
    "+1" to "الولايات المتحدة (+1)"
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onInstantRegister: (UserProfile) -> Unit = {},
    onSavePendingRegistration: suspend (name: String, phone: String?, photoBase64: String?) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var autoSignInJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    // Professional Onboarding & Registration state
    var fullName by remember { mutableStateOf("") }
    var selectedCountryCode by remember { mutableStateOf("+964") }
    var showCountryDropdown by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var avatarBase64 by remember { mutableStateOf<String?>(null) }

    // OTP state
    var sentPhoneE164 by remember { mutableStateOf<String?>(null) }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var resendSecondsRemaining by remember { mutableIntStateOf(0) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = compressAvatarToBase64(context, uri)
                if (encoded != null) {
                    avatarBase64 = encoded
                } else {
                    errorMessage = "تعذر معالجة الصورة المختارة، جرّب صورة أخرى"
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        autoSignInJob = attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(resendSecondsRemaining) {
        if (resendSecondsRemaining > 0) {
            delay(1000L)
            resendSecondsRemaining--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Sleek Brand Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubble,
                            contentDescription = stringResource(R.string.app_name),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "سجّل اسمك ورقم هاتفك للدخول الفوري وبدء المحادثات المباشرة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Registration & Verification Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (verificationId == null) {
                        // Tappable Profile Photo Picker
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier
                                .clickable(enabled = !isSigningIn) {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("auth_avatar_picker")
                        ) {
                            UserAvatar(
                                name = fullName.ifBlank { "واتس" },
                                photoBase64 = avatarBase64,
                                size = 84.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "اختر صورة الحساب",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = if (avatarBase64 == null) "إضافة صورة شخصية (اختياري)" else "اضغط لتغيير الصورة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { if (it.length <= 80) fullName = it },
                            label = { Text("الاسم الكامل") },
                            placeholder = { Text("مثال: حسن محمد") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .height(56.dp)
                                        .clickable(enabled = !isSigningIn) { showCountryDropdown = true }
                                        .testTag("country_code_selector")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = selectedCountryCode,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDropDown,
                                            contentDescription = "اختر رمز الدولة"
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showCountryDropdown,
                                    onDismissRequest = { showCountryDropdown = false }
                                ) {
                                    CommonCountryCodes.forEach { (code, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                selectedCountryCode = code
                                                showCountryDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it },
                                label = { Text("رقم الهاتف") },
                                placeholder = { Text("7701234567") },
                                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phone_number_input")
                            )
                        }

                        AnimatedVisibility(visible = errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        val e164Preview = remember(selectedCountryCode, phoneInput) {
                            normalizePhoneToE164(selectedCountryCode, phoneInput)
                        }

                        // Primary CTA: Instant Registration & Enter App Immediately
                        Button(
                            onClick = {
                                val cleanName = fullName.trim()
                                errorMessage = null
                                infoMessage = null
                                if (cleanName.isEmpty()) {
                                    errorMessage = "أدخل اسمك الكامل للمتابعة"
                                    return@Button
                                }
                                if (!isValidE164Phone(e164Preview)) {
                                    errorMessage = "أدخل رقم هاتف صحيحاً (مثال: 7701234567)"
                                    return@Button
                                }
                                val digitsTail = e164Preview.filter { it.isDigit() }.takeLast(4).ifEmpty { "01" }
                                val handleBase = cleanName.lowercase()
                                    .replace(Regex("[^a-z0-9_]"), "_")
                                    .trim('_')
                                    .ifEmpty { "user" }
                                val localUid = "local_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                                val profile = UserProfile(
                                    id = localUid,
                                    uid = localUid,
                                    displayName = cleanName.take(80),
                                    phoneNumber = e164Preview,
                                    handle = "${handleBase.take(16)}_$digitsTail",
                                    about = "مرحباً! أستخدم واتس غرام",
                                    photoBase64 = avatarBase64,
                                    online = true
                                )
                                autoSignInJob?.cancel()
                                onInstantRegister(profile)
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("instant_register_button")
                        ) {
                            Text(
                                text = "إنشاء الحساب والدخول فوراً",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null
                            )
                        }

                        // Secondary Option: Real Firebase OTP Verification via SMS
                        OutlinedButton(
                            onClick = {
                                val activeAutoJob = autoSignInJob
                                autoSignInJob = null
                                errorMessage = null
                                infoMessage = null
                                if (!isValidE164Phone(e164Preview)) {
                                    errorMessage = "أدخل رقم هاتف صحيحاً مع رمز الدولة لإرسال رمز التحقق"
                                    return@OutlinedButton
                                }
                                isSigningIn = true
                                scope.launch {
                                    activeAutoJob?.cancel()
                                    if (fullName.isNotBlank() || avatarBase64 != null) {
                                        onSavePendingRegistration(
                                            fullName.trim().ifBlank { e164Preview },
                                            e164Preview,
                                            avatarBase64
                                        )
                                    }
                                    when (val res = requestPhoneOtp(context, e164Preview)) {
                                        is PhoneVerificationResult.CodeSent -> {
                                            sentPhoneE164 = e164Preview
                                            verificationId = res.verificationId
                                            resendToken = res.resendToken
                                            resendSecondsRemaining = 60
                                            infoMessage = "تم إرسال رمز التحقق إلى $e164Preview"
                                            isSigningIn = false
                                        }
                                        is PhoneVerificationResult.AutoVerified -> {
                                            signInWithPhoneCredential(res.credential)
                                                .onSuccess {
                                                    isSigningIn = false
                                                    onAuthSuccess()
                                                }
                                                .onFailure { err ->
                                                    isSigningIn = false
                                                    errorMessage = err.localizedMessage ?: "تعذر إتمام التحقق التلقائي"
                                                }
                                        }
                                        is PhoneVerificationResult.Error -> {
                                            isSigningIn = false
                                            errorMessage = res.message
                                        }
                                    }
                                }
                            },
                            enabled = !isSigningIn && phoneInput.isNotBlank(),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_otp_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جارٍ إرسال الرمز...")
                            } else {
                                Icon(Icons.Filled.Sms, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("التحقق برمز OTP (مزامنة سحابية)")
                            }
                        }
                    } else {
                        // Step 2: Enter 6-digit OTP code
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الرقم: ${sentPhoneE164 ?: phoneInput}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = {
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                    infoMessage = null
                                },
                                enabled = !isSigningIn,
                                modifier = Modifier.testTag("change_phone_button")
                            ) {
                                Text("رجوع")
                            }
                        }

                        if (infoMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = infoMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { input -> otpCode = input.filter { it.isDigit() }.take(6) },
                            label = { Text("رمز التحقق (6 أرقام)") },
                            placeholder = { Text("123456") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = {
                                val activeVerId = verificationId ?: return@Button
                                errorMessage = null
                                isSigningIn = true
                                scope.launch {
                                    verifyPhoneOtp(activeVerId, otpCode)
                                        .onSuccess {
                                            isSigningIn = false
                                            onAuthSuccess()
                                        }
                                        .onFailure { err ->
                                            isSigningIn = false
                                            errorMessage = err.localizedMessage ?: "رمز التحقق غير صحيح"
                                        }
                                }
                            },
                            enabled = !isSigningIn && otpCode.length == 6,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جارٍ التحقق...")
                            } else {
                                Text("تأكيد الرمز والدخول للتطبيق")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val targetPhone = sentPhoneE164 ?: return@OutlinedButton
                                errorMessage = null
                                isSigningIn = true
                                scope.launch {
                                    when (val res = requestPhoneOtp(context, targetPhone, resendToken)) {
                                        is PhoneVerificationResult.CodeSent -> {
                                            verificationId = res.verificationId
                                            resendToken = res.resendToken
                                            resendSecondsRemaining = 60
                                            infoMessage = "تمت إعادة إرسال الرمز إلى $targetPhone"
                                            isSigningIn = false
                                        }
                                        is PhoneVerificationResult.AutoVerified -> {
                                            signInWithPhoneCredential(res.credential)
                                                .onSuccess {
                                                    isSigningIn = false
                                                    onAuthSuccess()
                                                }
                                                .onFailure { err ->
                                                    isSigningIn = false
                                                    errorMessage = err.localizedMessage
                                                }
                                        }
                                        is PhoneVerificationResult.Error -> {
                                            isSigningIn = false
                                            errorMessage = res.message
                                        }
                                    }
                                }
                            },
                            enabled = !isSigningIn && resendSecondsRemaining == 0,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("resend_otp_button")
                        ) {
                            Text(
                                if (resendSecondsRemaining > 0) {
                                    "إعادة إرسال الرمز خلال $resendSecondsRemaining ث"
                                } else {
                                    "إعادة إرسال رمز التحقق"
                                }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "  أو  ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    OutlinedButton(
                        onClick = {
                            val activeAutoJob = autoSignInJob
                            autoSignInJob = null
                            errorMessage = null
                            infoMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { diag ->
                                    isSigningIn = false
                                    errorMessage = buildString {
                                        append("تم إلغاء الدخول عبر Google. يمكنك التسجيل مباشرة أعلاه بالاسم ورقم الهاتف للدخول فوراً.")
                                        if (!diag.isNullOrBlank()) {
                                            append("\n\n")
                                            append(diag)
                                        }
                                    }
                                },
                                pendingAutoSignInJob = activeAutoJob
                            )
                        },
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        Text(
                            text = stringResource(R.string.sign_in_with_google),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.encrypted_badge),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
