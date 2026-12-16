package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalWatsChatColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndProfileScreen(
    userProfile: UserProfile?,
    themeMode: ThemeMode,
    readReceiptsEnabled: Boolean,
    enterToSend: Boolean,
    isBusy: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onToggleReadReceipts: (Boolean) -> Unit,
    onToggleEnterToSend: (Boolean) -> Unit,
    onUpdateProfile: (UserProfile, String, String, String, () -> Unit) -> Unit,
    onCopyHandle: (String) -> Unit,
    onSignOutClick: () -> Unit
) {
    val watsColors = LocalWatsChatColors.current
    val clipboard = LocalClipboardManager.current
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.tab_settings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = watsColors.topBarContainer)
        )
        HorizontalDivider(color = watsColors.divider, thickness = 0.7.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            // Profile Header Card
            item {
                if (userProfile != null) {
                    Surface(
                        tonalElevation = 1.dp,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .clickable { showEditProfileDialog = true }
                            .testTag("edit_profile_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                name = userProfile.displayName,
                                photoUrl = userProfile.photoUrl,
                                isOnline = true,
                                size = 64.dp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile.displayName,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = userProfile.about,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "@${userProfile.handle}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "تعديل الملف الشخصي",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Copy Handle Card
                    ListItem(
                        headlineContent = { Text("نسخ معرّف التواصل الخاص بك") },
                        supportingContent = { Text("@${userProfile.handle} — أرسله لأصدقائك لإضافتك") },
                        leadingContent = {
                            Icon(
                                Icons.Filled.AlternateEmail,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingContent = {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(userProfile.handle))
                                    onCopyHandle(userProfile.handle)
                                },
                                modifier = Modifier.testTag("copy_handle_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ")
                            }
                        },
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(userProfile.handle))
                            onCopyHandle(userProfile.handle)
                        }
                    )
                    HorizontalDivider(color = watsColors.divider)
                }
            }

            item {
                ListItem(
                    headlineContent = { Text("مظهر التطبيق") },
                    supportingContent = { Text(themeMode.labelAr) },
                    leadingContent = {
                        Icon(
                            Icons.Filled.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .clickable { showThemeDialog = true }
                        .testTag("theme_settings_item")
                )

                ListItem(
                    headlineContent = { Text("مؤشرات قراءة الرسائل") },
                    supportingContent = { Text("عرض علامات الصح الزرقاء عند قراءة الرسائل") },
                    leadingContent = {
                        Icon(
                            Icons.Filled.DoneAll,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = readReceiptsEnabled,
                            onCheckedChange = onToggleReadReceipts,
                            modifier = Modifier.testTag("read_receipts_switch")
                        )
                    }
                )

                ListItem(
                    headlineContent = { Text("مفتاح الإدخال للإرسال") },
                    supportingContent = { Text("إرسال الرسالة مباشرة عند الضغط على زر الإدخال في لوحة المفاتيح") },
                    leadingContent = {
                        Icon(
                            Icons.Filled.KeyboardReturn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = enterToSend,
                            onCheckedChange = onToggleEnterToSend,
                            modifier = Modifier.testTag("enter_to_send_switch")
                        )
                    }
                )

                HorizontalDivider(color = watsColors.divider)
                Spacer(modifier = Modifier.height(20.dp))

                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out))
                }
            }
        }
    }

    if (showEditProfileDialog && userProfile != null) {
        var name by remember(userProfile) { mutableStateOf(userProfile.displayName) }
        var about by remember(userProfile) { mutableStateOf(userProfile.about) }
        var handle by remember(userProfile) { mutableStateOf(userProfile.handle) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("الاسم") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = about,
                        onValueChange = { if (it.length <= 160) about = it },
                        label = { Text("الحالة / نبذة") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_about_input")
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it.lowercase() },
                        label = { Text("المعرّف (إنجليزي وأرقام)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_handle_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(userProfile, name, about, handle) {
                            showEditProfileDialog = false
                        }
                    },
                    enabled = !isBusy && name.isNotBlank() && handle.isNotBlank(),
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("اختر المظهر") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = {
                                    onChangeThemeMode(mode)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode.labelAr)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}
