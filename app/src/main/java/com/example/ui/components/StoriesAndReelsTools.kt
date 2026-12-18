package com.example.ui.components

import android.net.Uri
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.data.model.SocialPost
import com.example.data.model.SocialStory
import com.example.data.model.StoryExtendedMeta
import com.example.data.model.UserProfile
import kotlinx.coroutines.launch

private val ExtendedStoryColors = listOf("#0B2559", "#1D4ED8", "#0284C7", "#1E3A8A", "#0F172A")
private val StoryStickerEmojis = listOf("✨", "🔥", "🎉", "❤️", "🚀", "🎧")

@Composable
fun ExtendedStoryComposerDialog(
    onDismiss: () -> Unit,
    onCreateStory: (
        mediaType: String,
        text: String,
        bgHex: String,
        imageBase64: String?,
        videoUri: String?,
        meta: StoryExtendedMeta
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var bgHex by remember { mutableStateOf(ExtendedStoryColors.first()) }
    var imageBase64 by remember { mutableStateOf<String?>(null) }
    var videoUri by remember { mutableStateOf<String?>(null) }
    var isDualCamera by remember { mutableStateOf(false) }
    var audienceType by remember { mutableStateOf("all") }
    var musicTitle by remember { mutableStateOf("") }
    var stickerEmoji by remember { mutableStateOf<String?>(null) }
    var locationTag by remember { mutableStateOf("") }
    var linkUrl by remember { mutableStateOf("") }
    var interactiveMode by remember { mutableStateOf("none") } // "none"|"poll"|"quiz"|"qa"|"countdown"
    var interactiveTitle by remember { mutableStateOf("") }
    var optionA by remember { mutableStateOf("نعم 👍") }
    var optionB by remember { mutableStateOf("بالتأكيد 🚀") }
    var correctIdx by remember { mutableIntStateOf(0) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                imageBase64 = compressUriToBase64(context, uri)
                videoUri = null
            }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoUri = uri.toString()
            imageBase64 = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء قصة متقدمة ✨", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نص القصة أو الوصف") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_text_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (imageBase64 != null) "صورة ✓" else "صورة") }
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (videoUri != null) "فيديو ✓" else "فيديو") }
                }

                FilterChip(
                    selected = isDualCamera,
                    onClick = { isDualCamera = !isDualCamera },
                    label = { Text("وضع الكاميرا المزدوجة 📷") },
                    leadingIcon = { Icon(Icons.Filled.Cameraswitch, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("story_dual_camera_chip")
                )

                Text("الجمهور والخصوصية:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all" to "الكل", "close_friends" to "الأصدقاء المقربون ⭐", "custom_hide" to "إخفاء عن محددين").forEach { (k, lbl) ->
                        FilterChip(
                            selected = audienceType == k,
                            onClick = { audienceType = k },
                            label = { Text(lbl) },
                            modifier = Modifier.testTag("story_audience_$k")
                        )
                    }
                }

                Text("إضافات القصة (موسيقى / موقع / رابط / ملصق):", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = musicTitle,
                    onValueChange = { musicTitle = it },
                    label = { Text("🎵 مقطع موسيقي (مثال: موسيقى هادئة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("story_music_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = locationTag,
                        onValueChange = { locationTag = it },
                        label = { Text("📍 الموقع") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = { linkUrl = it },
                        label = { Text("🔗 رابط") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StoryStickerEmojis.forEach { emoji ->
                        FilterChip(
                            selected = stickerEmoji == emoji,
                            onClick = { stickerEmoji = if (stickerEmoji == emoji) null else emoji },
                            label = { Text(emoji) }
                        )
                    }
                }

                Text("ملصق تفاعلي:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "none" to "بدون",
                        "poll" to "استطلاع",
                        "quiz" to "اختبار",
                        "qa" to "اسألني",
                        "countdown" to "عدّ تنازلي"
                    ).forEach { (k, lbl) ->
                        FilterChip(
                            selected = interactiveMode == k,
                            onClick = { interactiveMode = k },
                            label = { Text(lbl) },
                            modifier = Modifier.testTag("story_sticker_mode_$k")
                        )
                    }
                }

                if (interactiveMode != "none") {
                    OutlinedTextField(
                        value = interactiveTitle,
                        onValueChange = { interactiveTitle = it },
                        label = {
                            Text(
                                when (interactiveMode) {
                                    "poll" -> "سؤال الاستطلاع"
                                    "quiz" -> "سؤال الاختبار"
                                    "qa" -> "اطرح سؤالاً لمتابعيك"
                                    else -> "عنوان الحدث للعد التنازلي"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("story_interactive_title_input")
                    )
                    if (interactiveMode == "poll" || interactiveMode == "quiz") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = optionA,
                                onValueChange = { optionA = it },
                                label = { Text("الخيار 1") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = optionB,
                                onValueChange = { optionB = it },
                                label = { Text("الخيار 2") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (interactiveMode == "quiz") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = correctIdx == 0, onClick = { correctIdx = 0 }, label = { Text("الصحيح: 1") })
                                FilterChip(selected = correctIdx == 1, onClick = { correctIdx = 1 }, label = { Text("الصحيح: 2") })
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExtendedStoryColors.forEach { hex ->
                        val c = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (bgHex == hex) 3.dp else 1.dp,
                                    color = if (bgHex == hex) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { bgHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val type = when {
                        videoUri != null -> "video"
                        imageBase64 != null -> "image"
                        else -> "text"
                    }
                    val meta = StoryExtendedMeta(
                        musicTitle = musicTitle.trim().takeIf { it.isNotEmpty() },
                        stickerEmoji = stickerEmoji,
                        locationTag = locationTag.trim().takeIf { it.isNotEmpty() },
                        linkUrl = linkUrl.trim().takeIf { it.isNotEmpty() },
                        audienceType = audienceType,
                        isDualCamera = isDualCamera,
                        pollQuestion = if (interactiveMode == "poll") interactiveTitle.ifBlank { "ما رأيك؟" } else null,
                        pollOptions = if (interactiveMode == "poll") listOf(optionA, optionB) else emptyList(),
                        quizQuestion = if (interactiveMode == "quiz") interactiveTitle.ifBlank { "اختبر معلوماتك" } else null,
                        quizOptions = if (interactiveMode == "quiz") listOf(optionA, optionB) else emptyList(),
                        quizCorrectIdx = correctIdx,
                        qaPrompt = if (interactiveMode == "qa") interactiveTitle.ifBlank { "اسألني أي شيء!" } else null,
                        countdownTitle = if (interactiveMode == "countdown") interactiveTitle.ifBlank { "حدث قريب ⏳" } else null,
                        countdownMillis = if (interactiveMode == "countdown") System.currentTimeMillis() + 86_400_000L else null
                    )
                    onCreateStory(type, text, bgHex, imageBase64, videoUri, meta)
                },
                modifier = Modifier.testTag("publish_story_button")
            ) { Text("نشر القصة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun EnhancedStoryViewerDialog(
    story: SocialStory,
    currentUserId: String,
    onDelete: (String) -> Unit,
    onSaveToHighlight: (title: String, emoji: String, storyId: String) -> Unit = { _, _, _ -> },
    onVotePoll: (storyId: String, optionIdx: Int) -> Unit = { _, _ -> },
    onSubmitQaAnswer: (storyId: String, answer: String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val bgColor = remember(story.backgroundHex) {
        try {
            Color(android.graphics.Color.parseColor(story.backgroundHex))
        } catch (_: Exception) {
            Color(0xFF0B2559)
        }
    }
    var selectedQuizIdx by remember(story.id) { mutableStateOf<Int?>(null) }
    var qaDraft by remember(story.id) { mutableStateOf("") }
    var showHighlightPicker by remember { mutableStateOf(false) }
    var highlightTitle by remember(story.id) { mutableStateOf("أجمل اللحظات") }
    var showCustomHighlightInput by remember(story.id) { mutableStateOf(false) }
    var showCustomHighlightInput by remember(story.id) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = bgColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .testTag("enhanced_story_viewer_${story.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = story.authorName, photoBase64 = story.authorPhotoBase64, size = 40.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(story.authorName, color = Color.White, fontWeight = FontWeight.Bold)
                        val audienceBadge = when (story.audienceType) {
                            "close_friends" -> "⭐ الأصدقاء المقربون"
                            "custom_hide" -> "🔒 مخصصة"
                            else -> "🌐 عامة"
                        }
                        Text(
                            text = "${story.seenBy.size} مشاهدة • $audienceBadge",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    if (story.authorId == currentUserId) {
                        IconButton(
                            onClick = { showHighlightPicker = true },
                            modifier = Modifier.testTag("story_save_highlight_btn")
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = "حفظ في أبرز القصص", tint = Color.White)
                        }
                        IconButton(onClick = {
                            onDelete(story.id)
                            onDismiss()
                        }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف القصة", tint = Color.White)
                        }
                    }
                }

                if (showHighlightPicker) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("حفظ في أبرز القصص ✨", color = Color.White, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("أجمل اللحظات", "سفر ✈️", "إنجازات 🚀").forEach { preset ->
                                    FilterChip(
                                        selected = !showCustomHighlightInput && highlightTitle == preset,
                                        onClick = {
                                            highlightTitle = preset
                                            showCustomHighlightInput = false
                                        },
                                        label = { Text(preset, color = Color.White) }
                                    )
                                }
                                FilterChip(
                                    selected = showCustomHighlightInput,
                                    onClick = { showCustomHighlightInput = !showCustomHighlightInput },
                                    label = { Text("مخصص ✏️", color = Color.White) }
                                )
                            }
                            if (showCustomHighlightInput) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    BasicTextField(
                                        value = highlightTitle,
                                        onValueChange = { highlightTitle = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                        cursorBrush = SolidColor(Color(0xFF38BDF8)),
                                        modifier = Modifier.fillMaxWidth().testTag("highlight_title_input")
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { showHighlightPicker = false }) { Text("إلغاء", color = Color.White) }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val finalTitle = highlightTitle.trim().ifBlank { "أجمل اللحظات" }
                                        onSaveToHighlight(finalTitle, story.stickerEmoji ?: "✨", story.id)
                                        showHighlightPicker = false
                                    },
                                    modifier = Modifier.testTag("confirm_save_highlight_btn")
                                ) { Text("حفظ") }
                            }
                        }
                    }
                }

                if (story.isDualCamera) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Cameraswitch, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("التقاط بالكاميرا المزدوجة (أمامية + خلفية)", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                val bmp = remember(story.imageBase64) { story.imageBase64?.let { decodeBase64ToBitmap(it) } }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "صورة القصة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else if (!story.videoUri.isNullOrBlank() && Build.FINGERPRINT != "robolectric") {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(Uri.parse(story.videoUri))
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                start()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                if (story.text.isNotBlank()) {
                    Text(
                        text = "${story.stickerEmoji?.let { "$it " } ?: ""}${story.text}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!story.musicTitle.isNullOrBlank() || !story.locationTag.isNullOrBlank() || !story.linkUrl.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        story.musicTitle?.let { m ->
                            AssistChip(
                                onClick = {},
                                label = { Text(m, color = Color.White) },
                                leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFF38BDF8)) }
                            )
                        }
                        story.locationTag?.let { loc ->
                            AssistChip(
                                onClick = {},
                                label = { Text(loc, color = Color.White) },
                                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color(0xFF38BDF8)) }
                            )
                        }
                        story.linkUrl?.let { link ->
                            AssistChip(
                                onClick = {},
                                label = { Text(link, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = Color(0xFF38BDF8)) }
                            )
                        }
                    }
                }

                if (!story.pollQuestion.isNullOrBlank() && story.pollOptions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Poll, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(story.pollQuestion, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            val totalVotes = story.pollVotes.values.sum().coerceAtLeast(1L)
                            story.pollOptions.forEachIndexed { idx, opt ->
                                val count = story.pollVotes[idx.toString()] ?: 0L
                                OutlinedButton(
                                    onClick = { onVotePoll(story.id, idx) },
                                    modifier = Modifier.fillMaxWidth().testTag("story_poll_opt_$idx")
                                ) {
                                    Text("$opt ($count)", color = Color.White)
                                }
                                LinearProgressIndicator(
                                    progress = { (count.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f) },
                                    color = Color(0xFF38BDF8),
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }

                if (!story.quizQuestion.isNullOrBlank() && story.quizOptions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Quiz, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(story.quizQuestion, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            story.quizOptions.forEachIndexed { idx, opt ->
                                val picked = selectedQuizIdx == idx
                                val isRight = idx == story.quizCorrectIdx
                                Button(
                                    onClick = { selectedQuizIdx = idx },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val suffix = if (selectedQuizIdx != null && isRight) " ✓" else if (picked && !isRight) " ✗" else ""
                                    Text("$opt$suffix")
                                }
                            }
                        }
                    }
                }

                if (!story.qaPrompt.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("💬 ${story.qaPrompt}", color = Color.White, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = qaDraft,
                                    onValueChange = { qaDraft = it },
                                    placeholder = { Text("أجب هنا...", color = Color.White.copy(alpha = 0.7f)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    if (qaDraft.isNotBlank()) {
                                        onSubmitQaAnswer(story.id, qaDraft)
                                        qaDraft = ""
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال الإجابة", tint = Color(0xFF38BDF8))
                                }
                            }
                            story.qaAnswers.takeLast(3).forEach { ans ->
                                Text("• $ans", color = Color(0xFFBFDBFE), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (!story.countdownTitle.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1D4ED8).copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = Color(0xFF38BDF8))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("⏳ عدّ تنازلي: ${story.countdownTitle}", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("إغلاق", color = Color.White) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsStudioSheet(
    reels: List<SocialPost>,
    selectedSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onApplyTemplate: (caption: String, audioTitle: String, category: String) -> Unit,
    onLaunchLive: () -> Unit,
    onDismiss: () -> Unit
) {
    var trimEndPercent by remember { mutableFloatStateOf(1f) }
    val templates = remember {
        listOf(
            Triple("قالب السفر السريع 🌍", "لقطات من رحلتي اليوم عبر #مدار #سفر", "سفر سينمائي - Beat 120"),
            Triple("قالب الإنجاز اليومي ⚡", "3 خطوات لإنجاز يومك بنجاح #إنتاجية", "Focus LoFi Mix"),
            Triple("قالب التصوير الليلي 🌃", "أجواء المساء والإضاءة الزرقاء #تصوير", "Night Synthwave")
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "استوديو الريلز وإحصائيات المبدعين 🎬",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("سرعة التشغيل:", style = MaterialTheme.typography.labelLarge)
                listOf(0.5f, 1f, 1.5f, 2f).forEach { spd ->
                    FilterChip(
                        selected = selectedSpeed == spd,
                        onClick = { onSelectSpeed(spd) },
                        label = { Text("${spd}x") },
                        modifier = Modifier.testTag("reel_speed_$spd")
                    )
                }
            }

            Column {
                Text("قص المقطع (${(trimEndPercent * 100).toInt()}% من الطول):", style = MaterialTheme.typography.labelMedium)
                Slider(value = trimEndPercent, onValueChange = { trimEndPercent = it.coerceIn(0.2f, 1f) })
            }

            HorizontalDivider()
            Text("قوالب ريلز جاهزة (اضغط لاستخدام القالب):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            templates.forEachIndexed { idx, (name, caption, audio) ->
                Card(
                    onClick = { onApplyTemplate(caption, audio, "فيديو") },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth().testTag("reel_template_$idx")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(name, fontWeight = FontWeight.Bold)
                        Text("🎵 $audio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            val totalLikes = reels.sumOf { it.likedBy.size }
            val totalComments = reels.sumOf { it.commentCount }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${reels.size}", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                        Text("ريلز", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$totalLikes", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                        Text("إعجابات", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$totalComments", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                        Text("تعليقات", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Button(
                onClick = onLaunchLive,
                modifier = Modifier.fillMaxWidth().testTag("reels_start_live_button")
            ) {
                Text("بدء بث مباشر مع ضيف 🎥")
            }
        }
    }
}

@Composable
fun LiveStreamDialog(
    userProfile: UserProfile?,
    onPublishSummary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var topic by remember { mutableStateOf("بث مباشر تفاعلي على مدار") }
    var guestInvited by remember { mutableStateOf(false) }
    var hearts by remember { mutableIntStateOf(18) }
    val comments = remember { mutableStateListOf("أحمد: أهلاً بكم في البث! 🔥", "سارة: الصوت واضح جداً ✨") }
    var newComment by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF060D1E),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .testTag("live_stream_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = Color(0xFFEF4444), shape = RoundedCornerShape(8.dp)) {
                            Text("LIVE مباشر", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (guestInvited) "42" else "29", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text("❤️ $hearts", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0B2559), Color(0xFF1D4ED8)))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(userProfile?.displayName ?: "المضيف", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (guestInvited) "🎙️ مع ضيف مشارك في البث" else topic,
                            color = Color(0xFFBFDBFE),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(comments) { c ->
                        Text(c, color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newComment,
                        onValueChange = { newComment = it },
                        placeholder = { Text("تعليق مباشر...", color = Color.White.copy(alpha = 0.6f)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (newComment.isNotBlank()) {
                            comments.add("${userProfile?.displayName ?: "أنا"}: ${newComment.trim()}")
                            newComment = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = Color(0xFF38BDF8))
                    }
                    IconButton(
                        onClick = { hearts += 1 },
                        modifier = Modifier.testTag("live_heart_btn")
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "إعجاب", tint = Color(0xFF38BDF8))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { guestInvited = !guestInvited },
                        modifier = Modifier.weight(1f).testTag("live_invite_guest_btn")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (guestInvited) "ضيف نشط ✓" else "دعوة ضيف")
                    }
                    Button(
                        onClick = { onPublishSummary("🎥 بث مباشر مكتمل: $topic • تفاعل $hearts ❤️") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إنهاء وحفظ")
                    }
                }
            }
        }
    }
}
