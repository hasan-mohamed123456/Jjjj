package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectedSession
import com.example.data.model.Contact
import com.example.data.model.PrivacySettings
import com.example.data.model.StorageBreakdown
import com.example.data.model.UserProfile
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyMatrixSheet(
    privacySettings: PrivacySettings,
    offensiveKeywords: List<String>,
    restrictedUids: List<String>,
    mutedUids: List<String>,
    contacts: List<Contact>,
    onUpdatePrivacy: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onUpdateKeywords: (List<String>) -> Unit,
    onToggleRestricted: (String) -> Unit,
    onToggleMuted: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var keywordInput by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
                .verticalScroll(rememberScrollState())
                .testTag("privacy_matrix_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("الخصوصية والتحكم المتقدم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            PrivacySwitchRow(
                label = "إخفاء رقم الهاتف عن الغرباء",
                checked = privacySettings.hidePhoneNumber,
                tag = "privacy_hide_phone_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(hidePhoneNumber = it) } }
            )
            PrivacySwitchRow(
                label = "إخفاء حالة النشاط (متصل الآن)",
                checked = privacySettings.hideActivityStatus,
                tag = "privacy_hide_activity_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(hideActivityStatus = it) } }
            )
            PrivacySwitchRow(
                label = "مراجعة الإشارات (Tags) قبل عرضها بملفي",
                checked = privacySettings.reviewTagsBeforeShow,
                tag = "privacy_review_tags_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(reviewTagsBeforeShow = it) } }
            )

            HorizontalDivider()
            AudienceChoiceRow(
                title = "من يرى آخر ظهور:",
                selected = privacySettings.lastSeenAudience,
                options = listOf("الكل", "جهات الاتصال", "لا أحد"),
                onSelect = { opt -> onUpdatePrivacy { p -> p.copy(lastSeenAudience = opt) } }
            )
            AudienceChoiceRow(
                title = "من يرى الصورة الشخصية:",
                selected = privacySettings.profilePhotoAudience,
                options = listOf("الكل", "جهات الاتصال", "لا أحد"),
                onSelect = { opt -> onUpdatePrivacy { p -> p.copy(profilePhotoAudience = opt) } }
            )
            AudienceChoiceRow(
                title = "من يستطيع الاتصال بك أو إضافتك للمجموعات:",
                selected = privacySettings.callsAudience,
                options = listOf("الكل", "جهات الاتصال", "لا أحد"),
                onSelect = { opt -> onUpdatePrivacy { p -> p.copy(callsAudience = opt, groupsInviteAudience = opt) } }
            )
            AudienceChoiceRow(
                title = "ظهور الملف الشخصي:",
                selected = privacySettings.profileVisibility,
                options = listOf("عام", "الأصدقاء فقط", "خاص"),
                onSelect = { opt -> onUpdatePrivacy { p -> p.copy(profileVisibility = opt) } }
            )
            AudienceChoiceRow(
                title = "من يستطيع التعليق على منشوراتك:",
                selected = privacySettings.commentControlMode,
                options = listOf("الكل", "المتابعون", "لا أحد"),
                onSelect = { opt -> onUpdatePrivacy { p -> p.copy(commentControlMode = opt) } }
            )
            AudienceChoiceRow(
                title = "استلام الرسائل الواردة:",
                selected = privacySettings.messageRequestControl,
                options = listOf("طلبات المراسلة", "جهات الاتصال فقط", "إيقاف الطلبات"),
                onSelect = { opt -> onUpdatePrivacy { p -> p.copy(messageRequestControl = opt) } }
            )

            HorizontalDivider()
            Text("تصفية الكلمات المسيئة في التعليقات 🚫", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = keywordInput,
                    onValueChange = { keywordInput = it },
                    label = { Text("أضف كلمة لحجبها") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("offensive_keyword_input")
                )
                Button(
                    onClick = {
                        val clean = keywordInput.trim()
                        if (clean.isNotEmpty() && clean !in offensiveKeywords) {
                            onUpdateKeywords(offensiveKeywords + clean)
                            keywordInput = ""
                        }
                    },
                    modifier = Modifier.testTag("add_offensive_keyword_btn")
                ) { Text("إضافة") }
            }
            if (offensiveKeywords.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    offensiveKeywords.forEach { word ->
                        AssistChip(
                            onClick = { onUpdateKeywords(offensiveKeywords - word) },
                            label = { Text("$word ✕") },
                            modifier = Modifier.testTag("keyword_chip_$word")
                        )
                    }
                }
            }

            if (restrictedUids.isNotEmpty() || mutedUids.isNotEmpty()) {
                HorizontalDivider()
                Text("الحسابات المقيدة والمكتومة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                restrictedUids.forEach { uid ->
                    val name = contacts.firstOrNull { it.contactUid == uid }?.displayName ?: uid
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("مقيد: $name")
                        TextButton(onClick = { onToggleRestricted(uid) }) { Text("إلغاء التقييد") }
                    }
                }
                mutedUids.forEach { uid ->
                    val name = contacts.firstOrNull { it.contactUid == uid }?.displayName ?: uid
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("مكتوم: $name")
                        TextButton(onClick = { onToggleMuted(uid) }) { Text("إلغاء الكتم") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAndSessionsSheet(
    privacySettings: PrivacySettings,
    connectedSessions: List<ConnectedSession>,
    onUpdatePrivacy: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onAddSession: (String, String, String) -> Unit,
    onTerminateSession: (String) -> Unit,
    onTerminateAllOtherSessions: () -> Unit,
    onDismiss: () -> Unit
) {
    var twoFaHint by remember(privacySettings.twoFactorHint) { mutableStateOf(privacySettings.twoFactorHint) }
    var showAccountLifecycleDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
                .verticalScroll(rememberScrollState())
                .testTag("security_sessions_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("الأمان والأجهزة المتصلة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            PrivacySwitchRow(
                label = "التحقق بخطوتين (2FA)",
                checked = privacySettings.twoFactorEnabled,
                tag = "security_2fa_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(twoFactorEnabled = it) } }
            )
            if (privacySettings.twoFactorEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = twoFaHint,
                        onValueChange = { twoFaHint = it },
                        label = { Text("تلميح كلمة مرور التحقق") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onUpdatePrivacy { p -> p.copy(twoFactorHint = twoFaHint.trim()) } }) {
                        Text("حفظ")
                    }
                }
            }

            PrivacySwitchRow(
                label = "مفاتيح المرور (Passkeys)",
                checked = privacySettings.passkeysEnabled,
                tag = "security_passkeys_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(passkeysEnabled = it) } }
            )
            PrivacySwitchRow(
                label = "قفل البصمة أو قفل النظام",
                checked = privacySettings.biometricLockEnabled,
                tag = "security_biometric_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(biometricLockEnabled = it) } }
            )
            PrivacySwitchRow(
                label = "كتم المتصلين المجهولين",
                checked = privacySettings.muteUnknownCallers,
                tag = "security_mute_unknown_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(muteUnknownCallers = it) } }
            )
            PrivacySwitchRow(
                label = "حماية عنوان IP أثناء المكالمات",
                checked = privacySettings.protectIpInCalls,
                tag = "security_protect_ip_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(protectIpInCalls = it) } }
            )
            PrivacySwitchRow(
                label = "تنبيهات محاولات الاحتيال",
                checked = privacySettings.scamAlertsEnabled,
                tag = "security_scam_alerts_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(scamAlertsEnabled = it) } }
            )
            PrivacySwitchRow(
                label = "تصفية المحتوى الحساس تلقائياً",
                checked = privacySettings.sensitiveContentFilter,
                tag = "security_sensitive_filter_switch",
                onCheckedChange = { onUpdatePrivacy { p -> p.copy(sensitiveContentFilter = it) } }
            )

            Text("الحذف التلقائي للحساب عند عدم النشاط:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 3, 6, 12).forEach { months ->
                    FilterChip(
                        selected = privacySettings.autoDeleteAccountMonths == months,
                        onClick = { onUpdatePrivacy { p -> p.copy(autoDeleteAccountMonths = months) } },
                        label = { Text("$months أشهر") },
                        modifier = Modifier.testTag("autodelete_months_$months")
                    )
                }
            }

            HorizontalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("الجلسات والأجهزة (${connectedSessions.size})", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { onAddSession("Madar Web Chrome", "Web Browser", "بغداد") },
                    modifier = Modifier.testTag("add_connected_session_btn")
                ) { Text("+ ربط جهاز") }
            }

            connectedSessions.forEach { session ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.deviceName + if (session.isCurrent) " (هذا الجهاز)" else "",
                                fontWeight = FontWeight.Bold
                            )
                            Text("${session.platform} • ${session.locationLabel}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (!session.isCurrent) {
                            TextButton(
                                onClick = { onTerminateSession(session.id) },
                                modifier = Modifier.testTag("terminate_session_${session.id}")
                            ) {
                                Text("إنهاء", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (connectedSessions.count { !it.isCurrent } > 0) {
                OutlinedButton(
                    onClick = onTerminateAllOtherSessions,
                    modifier = Modifier.fillMaxWidth().testTag("terminate_other_sessions_btn")
                ) {
                    Text("إنهاء جميع الجلسات الأخرى", color = MaterialTheme.colorScheme.error)
                }
            }

            OutlinedButton(
                onClick = { showAccountLifecycleDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تعطيل أو إدارة إغلاق الحساب")
            }
        }
    }

    if (showAccountLifecycleDialog) {
        AlertDialog(
            onDismissRequest = { showAccountLifecycleDialog = false },
            title = { Text("إدارة دورة حياة الحساب") },
            text = {
                Text("يمكنك إيقاف ظهور ملفك الشخصي مؤقتاً بتفعيل وضع «خاص» من إعدادات الخصوصية، أو تصدير نسخة من بياناتك قبل حذف أي بيانات محلية.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePrivacy { p -> p.copy(profileVisibility = "خاص", hideActivityStatus = true) }
                        showAccountLifecycleDialog = false
                    }
                ) { Text("تفعيل الإيقاف المؤقت") }
            },
            dismissButton = {
                TextButton(onClick = { showAccountLifecycleDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageAndBackupSheet(
    storageBreakdown: StorageBreakdown,
    isPremiumMember: Boolean,
    registeredAccounts: List<UserProfile>,
    currentUserId: String,
    onClearCaches: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onTogglePremium: (Boolean) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var exportedJson by remember { mutableStateOf<String?>(null) }
    var importJsonInput by remember { mutableStateOf("") }
    var showImportBox by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
                .verticalScroll(rememberScrollState())
                .testTag("storage_backup_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("التخزين، النسخ الاحتياطي، ومدار بلس", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "المساحة المستخدمة: ${storageBreakdown.totalKb} كيلوبايت (${storageBreakdown.largeItemsCount} عناصر كبيرة)",
                        fontWeight = FontWeight.Bold
                    )
                    val maxTotal = storageBreakdown.totalKb.coerceAtLeast(1L).toFloat()
                    LinearProgressIndicator(
                        progress = { (storageBreakdown.mediaKb.toFloat() / maxTotal).coerceIn(0.05f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "الوسائط: ${storageBreakdown.mediaKb} KB • الصوتيات: ${storageBreakdown.audioKb} KB • الملفات: ${storageBreakdown.filesKb} KB • الملصقات: ${storageBreakdown.stickersKb} KB",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onClearCaches,
                        modifier = Modifier.fillMaxWidth().testTag("clear_cache_button")
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنظيف الذاكرة المؤقتة والملفات الكبيرة")
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("عضوية مدار بلس (Premium) 👑", fontWeight = FontWeight.Bold)
                        Text("رفع ملفات أوسع، شارة مميزة، وتخصيص متقدم للملف والمجلدات.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = isPremiumMember,
                        onCheckedChange = onTogglePremium,
                        modifier = Modifier.testTag("premium_member_switch")
                    )
                }
            }

            Text("النسخ الاحتياطي ونقل السجل (JSON)", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        scope.launch {
                            exportedJson = onExportBackupJson()
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("export_backup_btn")
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تصدير نسخة")
                }
                OutlinedButton(
                    onClick = { showImportBox = !showImportBox },
                    modifier = Modifier.weight(1f).testTag("toggle_import_backup_btn")
                ) {
                    Text("استيراد نسخة")
                }
            }

            exportedJson?.let { raw ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Text(
                            text = "تم إنشاء النسخة (${raw.length} حرف جاهز للنقل)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { clipboard.setText(AnnotatedString(raw)) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ النسخة الاحتياطية")
                        }
                    }
                }
            }

            if (showImportBox) {
                OutlinedTextField(
                    value = importJsonInput,
                    onValueChange = { importJsonInput = it },
                    label = { Text("ألصق نص النسخة الاحتياطية JSON هنا") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("import_backup_input")
                )
                Button(
                    onClick = {
                        if (importJsonInput.isNotBlank()) {
                            onImportBackupJson(importJsonInput)
                            importJsonInput = ""
                            showImportBox = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("confirm_import_backup_btn")
                ) { Text("استعادة الإعدادات والمجلدات") }
            }

            if (registeredAccounts.size > 1) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("تعدد الحسابات على الجهاز (${registeredAccounts.size})", fontWeight = FontWeight.Bold)
                }
                registeredAccounts.forEach { acc ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSwitchAccount(acc.uid) }
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        UserAvatar(name = acc.displayName, photoBase64 = acc.photoBase64, size = 34.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.displayName, fontWeight = FontWeight.SemiBold)
                            Text("@${acc.handle}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (acc.uid == currentUserId) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "نشط", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun AudienceChoiceRow(
    title: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                FilterChip(
                    selected = selected == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt) }
                )
            }
        }
    }
}
