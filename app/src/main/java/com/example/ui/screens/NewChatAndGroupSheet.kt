package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Contact
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalWatsChatColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatSheet(
    userProfile: UserProfile?,
    contactsState: UiState<List<Contact>>,
    isBusy: Boolean,
    initialGroupMode: Boolean = false,
    onDismiss: () -> Unit,
    onOpenSelfChat: (UserProfile) -> Unit,
    onOpenDirectChat: (UserProfile, Contact) -> Unit,
    onAddContactByHandle: (String) -> Unit,
    onCreateGroup: (UserProfile, String, List<Contact>) -> Unit
) {
    val watsColors = LocalWatsChatColors.current
    var isGroupMode by remember { mutableStateOf(initialGroupMode) }
    var handleInput by remember { mutableStateOf("") }
    var groupTitle by remember { mutableStateOf("") }
    val selectedForGroup = remember { mutableStateListOf<Contact>() }
    val contacts = (contactsState as? UiState.Success)?.data.orEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (isGroupMode) stringResource(R.string.new_group) else stringResource(R.string.new_chat),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (!isGroupMode) {
                // Add contact by Handle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text(stringResource(R.string.add_by_handle)) },
                        placeholder = { Text(stringResource(R.string.handle_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_contact_handle_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (handleInput.isNotBlank()) {
                                onAddContactByHandle(handleInput)
                                handleInput = ""
                            }
                        },
                        enabled = !isBusy && handleInput.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("add_contact_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.PersonAdd, contentDescription = "إضافة")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = watsColors.divider)

                if (userProfile != null) {
                    ListItem(
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.message_yourself),
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        supportingContent = { Text("مساحة سريعة لحفظ ملاحظاتك وصورك") },
                        leadingContent = {
                            UserAvatar(name = userProfile.displayName, isSelf = true, size = 44.dp)
                        },
                        modifier = Modifier
                            .clickable { onOpenSelfChat(userProfile) }
                            .testTag("sheet_self_chat_item")
                    )
                    ListItem(
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.new_group),
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        supportingContent = { Text("أنشئ محادثة جماعية") },
                        leadingContent = {
                            UserAvatar(name = "Group", isGroup = true, size = 44.dp)
                        },
                        modifier = Modifier
                            .clickable { isGroupMode = true }
                            .testTag("sheet_new_group_item")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "جهات الاتصال (${contacts.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (contacts.isEmpty()) {
                    Text(
                        text = "لا توجد جهات اتصال مضافة بعد. أدخل معرّف صديقك أعلاه لإضافته.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(contacts, key = { it.id }) { contact ->
                            ListItem(
                                headlineContent = { Text(contact.displayName) },
                                supportingContent = { Text("@${contact.handle} • ${contact.about}") },
                                leadingContent = {
                                    UserAvatar(
                                        name = contact.displayName,
                                        photoUrl = contact.photoUrl,
                                        size = 44.dp
                                    )
                                },
                                modifier = Modifier
                                    .clickable {
                                        if (userProfile != null) {
                                            onOpenDirectChat(userProfile, contact)
                                        }
                                    }
                                    .testTag("contact_item_${contact.contactUid}")
                            )
                        }
                    }
                }
            } else {
                // Group Creation Mode
                OutlinedTextField(
                    value = groupTitle,
                    onValueChange = { groupTitle = it },
                    label = { Text("اسم المجموعة") },
                    placeholder = { Text("مثال: مجموعة العائلة") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_title_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "اختر الأعضاء (${selectedForGroup.size} محدد):",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(contacts, key = { it.id }) { contact ->
                        val isSelected = selectedForGroup.any { it.contactUid == contact.contactUid }
                        ListItem(
                            headlineContent = { Text(contact.displayName) },
                            supportingContent = { Text("@${contact.handle}") },
                            leadingContent = {
                                UserAvatar(
                                    name = contact.displayName,
                                    photoUrl = contact.photoUrl,
                                    size = 40.dp
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            modifier = Modifier.clickable {
                                if (isSelected) {
                                    selectedForGroup.removeAll { it.contactUid == contact.contactUid }
                                } else {
                                    selectedForGroup.add(contact)
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { isGroupMode = false },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("رجوع")
                    }
                    Button(
                        onClick = {
                            if (userProfile != null && groupTitle.isNotBlank()) {
                                onCreateGroup(userProfile, groupTitle, selectedForGroup.toList())
                            }
                        },
                        enabled = !isBusy && groupTitle.isNotBlank() && userProfile != null,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_group_confirm_button")
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إنشاء")
                    }
                }
            }
        }
    }
}
