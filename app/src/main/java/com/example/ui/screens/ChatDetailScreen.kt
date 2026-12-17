package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.network.WebSocketStatus
import com.example.data.network.WebSocketStatusInfo
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.UserAvatar
import com.example.ui.components.compressUriToBase64
import com.example.ui.components.decodeBase64ToBitmap
import com.example.ui.components.formatMessageDayKey
import com.example.ui.components.formatMessageDayLabel
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.LocalWatsChatColors
import com.example.ui.theme.StarGold
import com.example.ui.viewmodel.ChatDetailViewModel
import kotlinx.coroutines.launch

private val QuickReactionEmojis = listOf("❤️", "👍", "😂", "😮", "😢", "🙏")
private val QuickComposerEmojis = listOf("😊", "😂", "❤️", "👍", "🙏", "🎉", "🔥", "😍", "🤝", "✨")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    viewModel: ChatDetailViewModel,
    userProfile: UserProfile?,
    readReceiptsEnabled: Boolean,
    enterToSend: Boolean,
    webSocketUrl: String = "",
    webSocketEnabled: Boolean = false,
    onSaveWebSocketConfig: (url: String, enabled: Boolean) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    onStartCall: (receiverUid: String, receiverName: String, callType: String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val chatState by viewModel.chat.collectAsStateWithLifecycle()
    val messagesState by viewModel.messages.collectAsStateWithLifecycle()
    val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val typingIndicator by viewModel.typingIndicator.collectAsStateWithLifecycle()
    val webSocketStatus by viewModel.webSocketStatus.collectAsStateWithLifecycle()

    val senderDisplayName = userProfile?.displayName ?: "أنا"
    DisposableEffect(viewModel.chatId, senderDisplayName) {
        viewModel.joinSocketChat(senderDisplayName)
        onDispose {
            viewModel.leaveSocketChat(senderDisplayName)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val currentChat = (chatState as? UiState.Success)?.data
        if (uri != null && currentChat != null) {
            scope.launch {
                val base64 = compressUriToBase64(context, uri)
                if (base64 != null) {
                    viewModel.sendImage(
                        chatThread = currentChat,
                        senderName = senderDisplayName,
                        caption = "",
                        imageBase64 = base64
                    )
                } else {
                    snackbarHostState.showSnackbar("تعذر معالجة الصورة المختارة")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    ChatDetailContent(
        currentUserId = viewModel.currentUserId,
        userProfile = userProfile,
        chatState = chatState,
        messagesState = messagesState,
        replyingTo = replyingTo,
        isSendingImage = isSending,
        readReceiptsEnabled = readReceiptsEnabled,
        enterToSend = enterToSend,
        typingIndicator = typingIndicator,
        webSocketStatus = webSocketStatus,
        webSocketUrl = webSocketUrl,
        webSocketEnabled = webSocketEnabled,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onStartCall = onStartCall,
        onMarkRead = { chat, messages ->
            viewModel.markRead(chat, messages, readReceiptsEnabled)
        },
        onSendText = { chat, text ->
            viewModel.sendText(chat, senderDisplayName, text)
        },
        onComposerChanged = { text ->
            viewModel.onComposerTextChanged(senderDisplayName, text)
        },
        onSaveWebSocketConfig = onSaveWebSocketConfig,
        onPickImage = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onSetReplyTarget = { viewModel.setReplyTarget(it) },
        onToggleReaction = { msg, emoji -> viewModel.toggleReaction(msg, emoji) },
        onToggleStar = { msg -> viewModel.toggleStar(msg) },
        onDeleteForEveryone = { msg -> viewModel.deleteForEveryone(msg) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailContent(
    currentUserId: String,
    userProfile: UserProfile?,
    chatState: UiState<ChatThread?>,
    messagesState: UiState<List<ChatMessage>>,
    replyingTo: ChatMessage?,
    isSendingImage: Boolean,
    readReceiptsEnabled: Boolean,
    enterToSend: Boolean,
    typingIndicator: String? = null,
    webSocketStatus: WebSocketStatusInfo = WebSocketStatusInfo(),
    webSocketUrl: String = "",
    webSocketEnabled: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onStartCall: (receiverUid: String, receiverName: String, callType: String) -> Unit,
    onMarkRead: (ChatThread, List<ChatMessage>) -> Unit,
    onSendText: (ChatThread, String) -> Unit,
    onComposerChanged: (String) -> Unit = {},
    onSaveWebSocketConfig: (String, Boolean) -> Unit = { _, _ -> },
    onPickImage: () -> Unit,
    onSetReplyTarget: (ChatMessage?) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onToggleStar: (ChatMessage) -> Unit,
    onDeleteForEveryone: (ChatMessage) -> Unit
) {
    val watsColors = LocalWatsChatColors.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var messageText by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showEmojiStrip by remember { mutableStateOf(false) }
    var showWebSocketDialog by remember { mutableStateOf(false) }
    var selectedMessageForMenu by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()

    val currentChat = (chatState as? UiState.Success)?.data
    val messageList = (messagesState as? UiState.Success)?.data.orEmpty()
    var previousMessageCount by remember(currentChat?.id) { mutableIntStateOf(0) }
    val showScrollToBottom by remember {
        derivedStateOf { listState.canScrollForward }
    }

    LaunchedEffect(currentChat?.id, messageList.size, readReceiptsEnabled) {
        if (currentChat != null) {
            onMarkRead(currentChat, messageList)
        }
        if (messageList.isNotEmpty() && searchQuery.isBlank()) {
            val isInitialLoad = previousMessageCount == 0
            val sentByMe = messageList.lastOrNull()?.senderId == currentUserId
            if (isInitialLoad) {
                listState.scrollToItem(messageList.lastIndex)
            } else if (messageList.size > previousMessageCount && (!listState.canScrollForward || sentByMe)) {
                listState.animateScrollToItem(messageList.lastIndex)
            }
        }
        previousMessageCount = messageList.size
    }

    val chatTitle = currentChat?.resolveTitle(currentUserId) ?: "المحادثة"
    val otherUid = currentChat?.memberUids?.firstOrNull { it != currentUserId }
    val chatSubtitle = when {
        !typingIndicator.isNullOrBlank() -> typingIndicator
        webSocketStatus.status == WebSocketStatus.CONNECTED -> "متصل مباشرة عبر WebSocket"
        currentChat?.chatType == "self" -> "ملاحظاتك الشخصية"
        currentChat?.chatType == "group" -> "${currentChat.memberUids.size} أعضاء"
        else -> "متصل عبر واتس شات"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(
                            name = chatTitle,
                            photoUrl = currentChat?.resolvePhotoUrl(currentUserId),
                            isGroup = currentChat?.chatType == "group",
                            isSelf = currentChat?.chatType == "self",
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = chatTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = chatSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!typingIndicator.isNullOrBlank() || webSocketStatus.status == WebSocketStatus.CONNECTED) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = watsColors.topBarContainer
                ),
                actions = {
                    IconButton(
                        onClick = { showWebSocketDialog = true },
                        modifier = Modifier.testTag("websocket_status_button")
                    ) {
                        val tint = when (webSocketStatus.status) {
                            WebSocketStatus.CONNECTED -> watsColors.unreadBadge
                            WebSocketStatus.ERROR -> MaterialTheme.colorScheme.error
                            WebSocketStatus.CONNECTING, WebSocketStatus.RECONNECTING -> MaterialTheme.colorScheme.primary
                            WebSocketStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Icon(
                            imageVector = Icons.Filled.Hub,
                            contentDescription = "حالة WebSocket: ${webSocketStatus.status.labelAr}",
                            tint = tint
                        )
                    }
                    if (currentChat?.chatType == "direct" && otherUid != null) {
                        IconButton(
                            onClick = { onStartCall(otherUid, chatTitle, "video") },
                            modifier = Modifier.testTag("chat_video_call_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = "مكالمة فيديو")
                        }
                        IconButton(
                            onClick = { onStartCall(otherUid, chatTitle, "voice") },
                            modifier = Modifier.testTag("chat_voice_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "مكالمة صوتية")
                        }
                    }
                    IconButton(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                        modifier = Modifier.testTag("chat_search_button")
                    ) {
                        Icon(
                            if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = "بحث في المحادثة"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        ChatWallpaperBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = searchOpen) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث داخل هذه المحادثة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Messages List
                Box(modifier = Modifier.weight(1f)) {
                    when (messagesState) {
                        is UiState.Loading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is UiState.Error -> {
                            Text(
                                text = (messagesState as UiState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp)
                            )
                        }
                        is UiState.Success -> {
                            val displayedMessages = remember(messageList, searchQuery) {
                                val q = searchQuery.trim().lowercase()
                                if (q.isEmpty()) messageList
                                else messageList.filter { it.text.lowercase().contains(q) }
                            }
                            if (displayedMessages.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(24.dp)
                                ) {
                                    Text(
                                        text = "اكتب رسالتك الأولى أدناه أو أرسل صورة لبدء الحوار",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("messages_lazy_list")
                                ) {
                                    itemsIndexed(
                                        items = displayedMessages,
                                        key = { _, it -> it.id }
                                    ) { index, msg ->
                                        val currentDayKey = formatMessageDayKey(msg.createdAt)
                                        val previousDayKey = if (index > 0) {
                                            formatMessageDayKey(displayedMessages[index - 1].createdAt)
                                        } else {
                                            null
                                        }
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            if (index == 0 || currentDayKey != previousDayKey) {
                                                DayDividerChip(
                                                    label = formatMessageDayLabel(msg.createdAt)
                                                )
                                            }
                                            MessageBubbleItem(
                                                message = msg,
                                                isMine = msg.senderId == currentUserId,
                                                isGroupChat = currentChat?.chatType == "group",
                                                currentUserId = currentUserId,
                                                memberCount = currentChat?.memberUids?.size ?: 1,
                                                onLongClick = { selectedMessageForMenu = msg }
                                            )
                                        }
                                    }
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showScrollToBottom && searchQuery.isBlank(),
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                ) {
                                    SmallFloatingActionButton(
                                        onClick = {
                                            scope.launch {
                                                listState.animateScrollToItem(displayedMessages.lastIndex)
                                            }
                                        },
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("scroll_to_bottom_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "الانتقال إلى أحدث رسالة"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Emoji Strip
                AnimatedVisibility(visible = showEmojiStrip) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            QuickComposerEmojis.forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 22.sp,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { messageText += emoji }
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                }

                // Reply Preview Bar
                AnimatedVisibility(visible = replyingTo != null) {
                    replyingTo?.let { replyMsg ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .padding(top = 4.dp),
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(36.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = replyMsg.senderName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (replyMsg.text.isNotBlank()) replyMsg.text else "📷 صورة",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onSetReplyTarget(null) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "إلغاء الرد")
                                }
                            }
                        }
                    }
                }

                // Composer Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = { showEmojiStrip = !showEmojiStrip },
                                modifier = Modifier.testTag("composer_emoji_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEmotions,
                                    contentDescription = "إيموجي",
                                    tint = if (showEmojiStrip) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = messageText,
                                onValueChange = {
                                    messageText = it
                                    onComposerChanged(it)
                                },
                                placeholder = { Text(stringResource(R.string.type_message_hint)) },
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = if (enterToSend) ImeAction.Send else ImeAction.Default
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (enterToSend && currentChat != null && messageText.isNotBlank()) {
                                            onSendText(currentChat, messageText)
                                            messageText = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("message_composer_input")
                            )
                            IconButton(
                                onClick = onPickImage,
                                enabled = !isSendingImage,
                                modifier = Modifier.testTag("composer_photo_button")
                            ) {
                                if (isSendingImage) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = "إرسال صورة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        onClick = {
                            if (currentChat != null && messageText.isNotBlank()) {
                                onSendText(currentChat, messageText)
                                messageText = ""
                            }
                        },
                        enabled = messageText.isNotBlank() && currentChat != null,
                        shape = CircleShape,
                        color = if (messageText.isNotBlank() && currentChat != null) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("send_message_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال",
                                tint = if (messageText.isNotBlank() && currentChat != null) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Message Long-Press Actions Sheet
    selectedMessageForMenu?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessageForMenu = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                // Quick Emoji Reactions Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickReactionEmojis.forEach { emoji ->
                        val isPicked = msg.reactions[currentUserId] == emoji
                        Surface(
                            shape = CircleShape,
                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    onToggleReaction(msg, emoji)
                                    selectedMessageForMenu = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
                HorizontalDivider(color = watsColors.divider)
                ListItem(
                    headlineContent = { Text("رد") },
                    leadingContent = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onSetReplyTarget(msg)
                        selectedMessageForMenu = null
                    }
                )
                val isStarred = currentUserId in msg.starredBy
                ListItem(
                    headlineContent = { Text(if (isStarred) "إزالة التمييز بنجمة" else "تمييز بنجمة") },
                    leadingContent = { Icon(Icons.Filled.Star, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleStar(msg)
                        selectedMessageForMenu = null
                    }
                )
                if (msg.text.isNotBlank() && !msg.deleted) {
                    ListItem(
                        headlineContent = { Text("نسخ النص") },
                        leadingContent = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(msg.text))
                            selectedMessageForMenu = null
                            scope.launch { snackbarHostState.showSnackbar("تم نسخ الرسالة") }
                        }
                    )
                }
                if (msg.senderId == currentUserId && !msg.deleted) {
                    ListItem(
                        headlineContent = { Text("حذف لدى الجميع", color = MaterialTheme.colorScheme.error) },
                        leadingContent = {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        modifier = Modifier.clickable {
                            onDeleteForEveryone(msg)
                            selectedMessageForMenu = null
                        }
                    )
                }
            }
        }
    }

    if (showWebSocketDialog) {
        WebSocketConfigDialog(
            initialUrl = webSocketUrl,
            initialEnabled = webSocketEnabled,
            statusInfo = webSocketStatus,
            onDismiss = { showWebSocketDialog = false },
            onSave = { url, enabled ->
                onSaveWebSocketConfig(url, enabled)
                showWebSocketDialog = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    message: ChatMessage,
    isMine: Boolean,
    isGroupChat: Boolean,
    currentUserId: String,
    memberCount: Int,
    onLongClick: () -> Unit
) {
    val watsColors = LocalWatsChatColors.current
    val bubbleColor = if (isMine) watsColors.outgoingBubble else watsColors.incomingBubble
    val alignment = if (isMine) Alignment.End else Alignment.Start
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }
    val isReadByOthers = message.readBy.any { it != currentUserId } || memberCount <= 1
    val isStarred = currentUserId in message.starredBy

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bubbleColor,
            shape = bubbleShape,
            shadowElevation = 1.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (!isMine && isGroupChat) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                if (!message.replyToText.isNullOrBlank() && !message.deleted) {
                    Surface(
                        color = watsColors.onBubble.copy(alpha = 0.07f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = message.replyToSenderName ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = watsColors.bubbleTimestamp
                                )
                            }
                        }
                    }
                }

                if (!message.imageBase64.isNullOrBlank() && !message.deleted) {
                    val bitmap = remember(message.imageBase64) { decodeBase64ToBitmap(message.imageBase64) }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "صورة مرسلة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .padding(bottom = if (message.text.isNotBlank()) 6.dp else 2.dp)
                        )
                    }
                }

                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontStyle = if (message.deleted) FontStyle.Italic else FontStyle.Normal
                        ),
                        color = if (message.deleted) watsColors.bubbleTimestamp else watsColors.onBubble
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isStarred) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "مميزة بنجمة",
                            tint = StarGold,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = formatMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = watsColors.bubbleTimestamp
                    )
                    if (isMine && !message.deleted) {
                        MessageStatusTicks(
                            isRead = isReadByOthers,
                            isDelivered = !message.isPendingWrite,
                            isPending = message.isPendingWrite,
                            tintDefault = watsColors.bubbleTimestamp
                        )
                    }
                }
            }
        }

        if (message.reactions.isNotEmpty() && !message.deleted) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = message.reactions.values.distinct().joinToString(" ") +
                        if (message.reactions.size > 1) " ${message.reactions.size}" else "",
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DayDividerChip(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 1.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}
