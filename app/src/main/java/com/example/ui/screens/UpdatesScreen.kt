package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.Contact
import com.example.data.model.StatusUpdate
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatChatTimestamp
import com.example.ui.theme.LocalWatsChatColors
import kotlinx.coroutines.delay

private val StatusColorPalette = listOf(
    "#008069",
    "#1D4ED8",
    "#7C3AED",
    "#BE185D",
    "#B45309",
    "#1F2937"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    contacts: List<Contact>,
    statusesState: UiState<List<StatusUpdate>>,
    isBusy: Boolean,
    showComposerExternal: Boolean,
    onDismissComposerExternal: () -> Unit,
    onOpenComposer: () -> Unit,
    onPostStatus: (UserProfile, String, String, List<Contact>, () -> Unit) -> Unit,
    onMarkSeen: (StatusUpdate) -> Unit,
    onDeleteStatus: (String) -> Unit
) {
    val watsColors = LocalWatsChatColors.current
    var viewingStatus by remember { mutableStateOf<StatusUpdate?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.tab_updates),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = watsColors.topBarContainer),
            actions = {
                IconButton(
                    onClick = onOpenComposer,
                    modifier = Modifier.testTag("updates_add_status_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "إضافة حالة")
                }
            }
        )

        HorizontalDivider(color = watsColors.divider, thickness = 0.7.dp)

        when (statusesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusesState.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
            is UiState.Success -> {
                val allStatuses = statusesState.data
                val myStatuses = allStatuses.filter { it.userId == currentUserId }
                val othersStatuses = allStatuses.filter { it.userId != currentUserId }
                val unseenStatuses = othersStatuses.filter { currentUserId !in it.seenBy }
                val seenStatuses = othersStatuses.filter { currentUserId in it.seenBy }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.status_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }

                    // My Status Card
                    item {
                        val latestMine = myStatuses.firstOrNull()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (latestMine != null) {
                                        viewingStatus = latestMine
                                    } else {
                                        onOpenComposer()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("my_status_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                UserAvatar(
                                    name = userProfile?.displayName ?: "حالتي",
                                    photoUrl = userProfile?.photoUrl,
                                    hasUnseenStatus = latestMine != null,
                                    size = 54.dp
                                )
                                if (latestMine == null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary)
                                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "أضف حالة",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.my_status),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (latestMine != null) {
                                        "${myStatuses.size} حالة • ${formatChatTimestamp(latestMine.createdAt)}"
                                    } else {
                                        stringResource(R.string.add_status_hint)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (latestMine != null) {
                                IconButton(onClick = onOpenComposer) {
                                    Icon(Icons.Filled.Add, contentDescription = "حالة جديدة")
                                }
                            }
                        }
                    }

                    if (myStatuses.size > 1) {
                        items(myStatuses, key = { "mine_${it.id}" }) { status ->
                            StatusRowItem(
                                status = status,
                                isUnseen = false,
                                onClick = { viewingStatus = status }
                            )
                        }
                    }

                    if (unseenStatuses.isNotEmpty()) {
                        item {
                            Text(
                                text = "التحديثات الأخيرة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                        items(unseenStatuses, key = { it.id }) { status ->
                            StatusRowItem(
                                status = status,
                                isUnseen = true,
                                onClick = {
                                    onMarkSeen(status)
                                    viewingStatus = status
                                }
                            )
                        }
                    }

                    if (seenStatuses.isNotEmpty()) {
                        item {
                            Text(
                                text = "التحديثات التي تمت مشاهدتها",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                        items(seenStatuses, key = { it.id }) { status ->
                            StatusRowItem(
                                status = status,
                                isUnseen = false,
                                onClick = { viewingStatus = status }
                            )
                        }
                    }

                    if (othersStatuses.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                            ) {
                                Text(
                                    text = "ستظهر هنا حالات أصدقائك خلال آخر 24 ساعة فور إضافتهم في جهات اتصالك.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposerExternal && userProfile != null) {
        StatusComposerSheet(
            isBusy = isBusy,
            onDismiss = onDismissComposerExternal,
            onPublish = { text, hex ->
                onPostStatus(userProfile, text, hex, contacts) {
                    onDismissComposerExternal()
                }
            }
        )
    }

    viewingStatus?.let { status ->
        StatusViewerDialog(
            status = status,
            isMine = status.userId == currentUserId,
            onDismiss = { viewingStatus = null },
            onDelete = {
                onDeleteStatus(status.id)
                viewingStatus = null
            }
        )
    }
}

@Composable
private fun StatusRowItem(
    status: StatusUpdate,
    isUnseen: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            name = status.authorName,
            photoUrl = status.authorPhotoUrl,
            hasUnseenStatus = isUnseen,
            size = 52.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.authorName,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${formatChatTimestamp(status.createdAt)} • ${status.text}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusComposerSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (String, String) -> Unit
) {
    var statusText by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(StatusColorPalette.first()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "إنشاء حالة جديدة",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Color Preview Card
            Surface(
                color = parseHexColor(selectedHex),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = statusText.ifBlank { "اكتب ما يدور في ذهنك..." },
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatusColorPalette.forEach { hex ->
                    val selected = selectedHex == hex
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedHex = hex }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = statusText,
                onValueChange = { if (it.length <= 500) statusText = it },
                label = { Text("نص الحالة") },
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_text_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onPublish(statusText, selectedHex) },
                enabled = !isBusy && statusText.isNotBlank(),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_status_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("نشر الحالة")
                }
            }
        }
    }
}

@Composable
private fun StatusViewerDialog(
    status: StatusUpdate,
    isMine: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(status.id) {
        val steps = 100
        for (i in 1..steps) {
            delay(50L)
            progress = i / steps.toFloat()
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(parseHexColor(status.backgroundColorHex))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        name = status.authorName,
                        photoUrl = status.authorPhotoUrl,
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = status.authorName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = formatChatTimestamp(status.createdAt),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (isMine) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "حذف الحالة",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "إغلاق",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = status.text,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${status.seenBy.size} مشاهدة",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

private fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        Color(0xFF008069)
    }
}
