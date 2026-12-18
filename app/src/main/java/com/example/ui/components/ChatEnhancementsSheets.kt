package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatManagementMeta
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.MadarBotEngine
import com.example.data.model.MadarUtilities
import com.example.data.model.ScheduledEvent
import com.example.ui.theme.LocalWatsChatColors

@Composable
fun FormattingAndSendOptionsBar(
    isSilent: Boolean,
    onToggleSilent: () -> Unit,
    isViewOnce: Boolean,
    onToggleViewOnce: () -> Unit,
    selectedEffect: String?,
    onSelectEffect: (String?) -> Unit,
    scheduleDelayMinutes: Int,
    onSelectScheduleMinutes: (Int) -> Unit,
    selectedTopic: String?,
    onClearTopic: () -> Unit,
    onInsertToken: (String) -> Unit,
    onOpenVideoNote: () -> Unit,
    onOpenBotRunner: () -> Unit,
    onMentionAll: () -> Unit
) {
    val watsColors = LocalWatsChatColors.current
    val effects = listOf("🎉" to "احتفال", "💖" to "قلوب", "🔥" to "حماس", "⚡" to "شرارة")
    val scheduleOptions = listOf(0 to "فوري", 5 to "5د", 30 to "30د", 60 to "ساعة")

    Surface(
        color = watsColors.glassSurface,
        border = BorderStroke(1.dp, watsColors.glassBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("composer_formatting_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatPillButton("B عريض", "fmt_bold_btn") { onInsertToken("*") }
                FormatPillButton("I مائل", "fmt_italic_btn") { onInsertToken("_") }
                FormatPillButton("S شطب", "fmt_strike_btn") { onInsertToken("~") }
                FormatPillButton("</>", "fmt_mono_btn") { onInsertToken("`") }
                FormatPillButton("مخفي ||", "fmt_spoiler_btn") { onInsertToken("||") }
                FormatPillButton("# وسم", "fmt_hashtag_btn") { onInsertToken("#") }
                FormatPillButton("@all", "fmt_mention_all_btn", onClick = onMentionAll)
                FormatPillButton("🎥 دائري", "open_video_note_btn", onClick = onOpenVideoNote)
                FormatPillButton("🤖 بوت", "open_bot_runner_btn", onClick = onOpenBotRunner)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isSilent,
                    onClick = onToggleSilent,
                    label = { Text("صامت", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("send_option_silent")
                )
                FilterChip(
                    selected = isViewOnce,
                    onClick = onToggleViewOnce,
                    label = { Text("عرض لمرة", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("send_option_view_once")
                )
                effects.forEach { (emoji, label) ->
                    FilterChip(
                        selected = selectedEffect == emoji,
                        onClick = { onSelectEffect(if (selectedEffect == emoji) null else emoji) },
                        label = { Text("$emoji $label", fontSize = 11.sp) },
                        modifier = Modifier.testTag("send_option_effect_$emoji")
                    )
                }
                scheduleOptions.forEach { (mins, lbl) ->
                    FilterChip(
                        selected = scheduleDelayMinutes == mins,
                        onClick = { onSelectScheduleMinutes(mins) },
                        label = { Text(lbl, fontSize = 11.sp) },
                        leadingIcon = if (mins > 0) {
                            { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(13.dp)) }
                        } else null,
                        modifier = Modifier.testTag("send_option_sched_$mins")
                    )
                }
                if (!selectedTopic.isNullOrBlank()) {
                    FilterChip(
                        selected = true,
                        onClick = onClearTopic,
                        label = { Text("الموضوع: $selectedTopic ✕", fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatPillButton(label: String, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun VideoNoteBubbleCard(
    message: ChatMessage,
    onTogglePlay: () -> Unit,
    isPlaying: Boolean
) {
    val watsColors = LocalWatsChatColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            onClick = onTogglePlay,
            shape = CircleShape,
            border = BorderStroke(
                3.dp,
                Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8)))
            ),
            color = Color(0xFF0B1E3D),
            modifier = Modifier
                .size(152.dp)
                .testTag("video_note_bubble_${message.id}")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل رسالة الفيديو الدائرية",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🎥 فيديو دائري",
                        color = Color(0xFF93C5FD),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${message.audioDurationSec.coerceAtLeast(3)} ثانية",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        if (message.text.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = watsColors.onBubble
            )
        }
    }
}

@Composable
fun ViewOnceMessageCard(
    message: ChatMessage,
    currentUserId: String,
    onRevealOnce: () -> Unit
) {
    val alreadyViewed = currentUserId in message.viewedBy
    var dialogOpen by remember(message.id) { mutableStateOf(false) }

    Surface(
        onClick = {
            if (!alreadyViewed) {
                dialogOpen = true
            }
        },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = if (alreadyViewed) 0.06f else 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("view_once_card_${message.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (alreadyViewed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = "عرض لمرة واحدة",
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (alreadyViewed) "تمت المشاهدة وتدمير الوسائط" else "رسالة للعرض لمرة واحدة (اضغط للفتح)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (alreadyViewed) "انتهت صلاحية العرض" else "تختفي تلقائياً بمجرد إغلاقها",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (dialogOpen) {
        AlertDialog(
            onDismissRequest = {
                dialogOpen = false
                onRevealOnce()
            },
            title = { Text("عرض لمرة واحدة 👁️") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = message.text.ifBlank { "محتوى خاص مؤمن للعرض لمرة واحدة" },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "سيتم إخفاء هذا المحتوى فور الإغلاق.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dialogOpen = false
                        onRevealOnce()
                    },
                    modifier = Modifier.testTag("close_view_once_dialog")
                ) {
                    Text("إغلاق وتدمير")
                }
            }
        )
    }
}

@Composable
fun VideoNoteComposerDialog(
    onDismiss: () -> Unit,
    onSendVideoNote: (caption: String, durationSec: Long) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var durationSec by remember { mutableLongStateOf(10L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رسالة فيديو دائرية 🎥") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF1D4ED8), Color(0xFF060D1E)))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                        Text("${durationSec}ث", color = Color(0xFF93C5FD), fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5L, 10L, 15L, 30L).forEach { sec ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = { durationSec = sec },
                            label = { Text("${sec}ث") }
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 200) caption = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_note_caption_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendVideoNote(caption.trim(), durationSec) },
                modifier = Modifier.testTag("send_video_note_confirm")
            ) {
                Text("إرسال الفيديو الدائري")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun InlineBotCommandDialog(
    onDismiss: () -> Unit,
    onExecuteBot: (botHandle: String, command: String) -> Unit
) {
    var selectedBot by remember { mutableStateOf(MadarBotEngine.builtInBots.first()) }
    var commandInput by remember { mutableStateOf("/help") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("مساعد البوتات داخل المحادثة")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MadarBotEngine.builtInBots.forEach { bot ->
                        FilterChip(
                            selected = selectedBot.handle == bot.handle,
                            onClick = {
                                selectedBot = bot
                                commandInput = bot.sampleCommands.firstOrNull() ?: "/help"
                            },
                            label = { Text("${bot.emoji} ${bot.name.take(14)}") }
                        )
                    }
                }
                Text(
                    text = selectedBot.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedBot.sampleCommands.forEach { sample ->
                        FilterChip(
                            selected = commandInput == sample,
                            onClick = { commandInput = sample },
                            label = { Text(sample, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    label = { Text("أمر البوت") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_bot_command_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onExecuteBot(selectedBot.handle, commandInput) },
                enabled = commandInput.isNotBlank(),
                modifier = Modifier.testTag("execute_bot_command_button")
            ) {
                Text("تنفيذ وإرسال")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupAndChannelManagementSheet(
    chat: ChatThread,
    messages: List<ChatMessage>,
    meta: ChatManagementMeta,
    events: List<ScheduledEvent>,
    currentUserId: String,
    activeTopicFilter: String?,
    onSelectTopicFilter: (String?) -> Unit,
    onAddTopic: (String) -> Unit,
    onTogglePinTopic: (String) -> Unit,
    onToggleHideMembers: (Boolean) -> Unit,
    onUpdatePermissions: (canPost: Boolean, canInvite: Boolean) -> Unit,
    onUpdateWelcomeMessage: (String) -> Unit,
    onResolveJoinRequest: (uid: String, approve: Boolean) -> Unit,
    onCreateEvent: (title: String, desc: String, location: String) -> Unit,
    onToggleEventRsvp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    var newTopic by remember { mutableStateOf("") }
    var welcomeDraft by remember(meta.welcomeMessage) { mutableStateOf(meta.welcomeMessage) }
    var evtTitle by remember { mutableStateOf("") }
    var evtLocation by remember { mutableStateOf("") }
    val watsColors = LocalWatsChatColors.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "إدارة ${chat.resolveTitle(currentUserId)} والمواضيع",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = tabIdx) {
                Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text("المواضيع") })
                Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text("الصلاحيات") })
                Tab(selected = tabIdx == 2, onClick = { tabIdx = 2 }, text = { Text("الفعاليات والتحليل") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (tabIdx) {
                0 -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newTopic,
                            onValueChange = { if (it.length <= 36) newTopic = it },
                            label = { Text("إضافة موضوع منفصل (Topic)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("group_topic_input")
                        )
                        Button(
                            onClick = {
                                if (newTopic.isNotBlank()) {
                                    onAddTopic(newTopic.trim())
                                    newTopic = ""
                                }
                            },
                            enabled = newTopic.isNotBlank(),
                            modifier = Modifier.testTag("group_add_topic_button")
                        ) { Text("إضافة") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        item {
                            ListItem(
                                headlineContent = { Text("عرض جميع الرسائل") },
                                trailingContent = {
                                    if (activeTopicFilter == null) Icon(Icons.Filled.Check, contentDescription = null)
                                },
                                modifier = Modifier.clickable {
                                    onSelectTopicFilter(null)
                                    onDismiss()
                                }
                            )
                        }
                        items(meta.topics) { topic ->
                            val isPinned = topic in meta.pinnedTopics
                            ListItem(
                                headlineContent = { Text("# $topic") },
                                supportingContent = { Text(if (isPinned) "موضوع مثبت" else "اضغط لفلترة الرسائل") },
                                trailingContent = {
                                    IconButton(onClick = { onTogglePinTopic(topic) }) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = "تثبيت الموضوع",
                                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                modifier = Modifier.clickable {
                                    onSelectTopicFilter(topic)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
                1 -> {
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ListItem(
                                headlineContent = { Text("إخفاء قائمة الأعضاء") },
                                supportingContent = { Text("يظهر المشرفون فقط للأعضاء الجدد") },
                                trailingContent = {
                                    Switch(checked = meta.hideMemberList, onCheckedChange = onToggleHideMembers)
                                }
                            )
                            ListItem(
                                headlineContent = { Text("السماح للأعضاء بالنشر") },
                                trailingContent = {
                                    Switch(
                                        checked = meta.memberCanPost,
                                        onCheckedChange = { onUpdatePermissions(it, meta.memberCanInvite) }
                                    )
                                }
                            )
                            ListItem(
                                headlineContent = { Text("السماح بدعوة أعضاء") },
                                trailingContent = {
                                    Switch(
                                        checked = meta.memberCanInvite,
                                        onCheckedChange = { onUpdatePermissions(meta.memberCanPost, it) }
                                    )
                                }
                            )
                            HorizontalDivider(color = watsColors.divider)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = welcomeDraft,
                                onValueChange = { if (it.length <= 200) welcomeDraft = it },
                                label = { Text("رسالة الترحيب التلقائية") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onUpdateWelcomeMessage(welcomeDraft.trim()) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("حفظ الرسالة الترحيبية")
                            }
                            if (meta.joinRequests.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("طلبات الانضمام المعلقة", fontWeight = FontWeight.Bold)
                            }
                        }
                        items(meta.joinRequests) { reqUid ->
                            ListItem(
                                headlineContent = { Text("طلب انضمام: $reqUid") },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { onResolveJoinRequest(reqUid, true) }) {
                                            Icon(Icons.Filled.Check, contentDescription = "موافقة", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { onResolveJoinRequest(reqUid, false) }) {
                                            Icon(Icons.Filled.Close, contentDescription = "رفض", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(modifier = Modifier.height(310.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("إحصائيات التفاعل", fontWeight = FontWeight.Bold)
                                    }
                                    val validMsgs = messages.filter { !it.deleted }
                                    val totalReactions = validMsgs.sumOf { it.reactions.size }
                                    Text("• إجمالي الرسائل والمنشورات: ${validMsgs.size}", style = MaterialTheme.typography.bodySmall)
                                    Text("• إجمالي التفاعلات والإعجابات: $totalReactions", style = MaterialTheme.typography.bodySmall)
                                    Text("• عدد الأعضاء/المشتركين: ${chat.memberUids.size}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = evtTitle,
                                onValueChange = { evtTitle = it },
                                label = { Text("إنشاء فعالية أو محادثة صوتية مجدولة") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = evtLocation,
                                    onValueChange = { evtLocation = it },
                                    label = { Text("المكان / الغرفة") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (evtTitle.isNotBlank()) {
                                            onCreateEvent(evtTitle.trim(), "فعالية مجدولة داخل ${chat.resolveTitle(currentUserId)}", evtLocation.ifBlank { "غرفة مدار الصوتية" })
                                            evtTitle = ""
                                            evtLocation = ""
                                        }
                                    },
                                    enabled = evtTitle.isNotBlank()
                                ) { Text("جدولة") }
                            }
                        }
                        val chatEvents = events.filter { it.scopeId == chat.id || it.scopeId == "global" }
                        items(chatEvents, key = { it.id }) { evt ->
                            val isGoing = currentUserId in evt.rsvpGoingUids
                            ListItem(
                                headlineContent = { Text(evt.title, fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text("${evt.location} • ${evt.rsvpGoingUids.size} مشارك", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingContent = { Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                trailingContent = {
                                    OutlinedButton(onClick = { onToggleEventRsvp(evt.id) }) {
                                        Text(if (isGoing) "حاضر ✅" else "تأكيد الحضور")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
