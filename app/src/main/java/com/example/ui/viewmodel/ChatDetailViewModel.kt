package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ChatDataSource
import com.example.data.firebase.MessageContentDraft
import com.example.data.local.LocalChatDataSource
import com.example.data.model.ChatManagementMeta
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Contact
import com.example.data.model.MadarBotEngine
import com.example.data.model.MadarUtilities
import com.example.data.model.MessageExtendedMeta
import com.example.data.model.ScheduledEvent
import com.example.data.model.UiState
import com.example.data.network.WebSocketChatClient
import com.example.data.network.WebSocketStatusInfo
import com.example.data.preferences.SmartMessageCrypto
import com.example.data.preferences.ThemePreferences
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flowOf
import java.util.Date
import java.util.UUID

class ChatDetailViewModel(
    private val repository: ChatDataSource,
    val currentUserId: String,
    val chatId: String,
    private val webSocketClient: WebSocketChatClient? = null,
    private val themePreferences: ThemePreferences? = null
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _replyingTo = MutableStateFlow<ChatMessage?>(null)
    val replyingTo: StateFlow<ChatMessage?> = _replyingTo.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _liveSocketMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _typingIndicator = MutableStateFlow<String?>(null)
    val typingIndicator: StateFlow<String?> = _typingIndicator.asStateFlow()

    val webSocketStatus: StateFlow<WebSocketStatusInfo> =
        webSocketClient?.status ?: MutableStateFlow(WebSocketStatusInfo())

    val chatDrafts: StateFlow<Map<String, String>> =
        (themePreferences?.chatDrafts ?: flowOf(emptyMap()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val chatManagementMap: StateFlow<Map<String, ChatManagementMeta>> =
        (themePreferences?.chatManagementMap ?: flowOf(emptyMap()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val messageExtendedMap: StateFlow<Map<String, MessageExtendedMeta>> =
        (themePreferences?.messageExtendedMap ?: flowOf(emptyMap()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val scheduledEvents: StateFlow<List<ScheduledEvent>> =
        (themePreferences?.scheduledEvents ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private var typingClearJob: Job? = null
    private var lastTypingSentMillis: Long = 0L

    init {
        if (webSocketClient != null) {
            viewModelScope.launch {
                webSocketClient.incomingMessages.collect { incoming ->
                    if (incoming.chatId == chatId) {
                        if (repository is LocalChatDataSource) {
                            repository.recordIncomingWebSocketMessage(incoming)
                        } else {
                            val ts = Timestamp(Date(incoming.timestampMillis))
                            val socketMsg = ChatMessage(
                                id = incoming.id,
                                chatId = incoming.chatId,
                                senderId = incoming.senderId,
                                senderName = incoming.senderName,
                                memberUids = listOf(currentUserId, incoming.senderId).distinct(),
                                messageType = "text",
                                text = incoming.text,
                                readBy = listOf(incoming.senderId),
                                createdAt = ts,
                                updatedAt = ts,
                                isPendingWrite = false
                            )
                            val existing = _liveSocketMessages.value
                            if (existing.none { it.id == socketMsg.id }) {
                                _liveSocketMessages.value = existing + socketMsg
                            }
                        }
                    }
                }
            }
            viewModelScope.launch {
                webSocketClient.typingEvents.collect { evt ->
                    if (evt.chatId == chatId && evt.senderId != currentUserId) {
                        typingClearJob?.cancel()
                        if (evt.isTyping) {
                            _typingIndicator.value = "${evt.senderName} يكتب الآن..."
                            typingClearJob = viewModelScope.launch {
                                delay(3500L)
                                _typingIndicator.value = null
                            }
                        } else {
                            _typingIndicator.value = null
                        }
                    }
                }
            }
        }
    }

    val chat: StateFlow<UiState<ChatThread?>> = repository.observeChat(currentUserId, chatId)
        .map<ChatThread?, UiState<ChatThread?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chat", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل المحادثة"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val messages: StateFlow<UiState<List<ChatMessage>>> = combine(
        repository.observeMessages(currentUserId, chatId),
        _liveSocketMessages,
        messageExtendedMap
    ) { persisted, liveSocket, metaMap ->
        val seenIds = persisted.map { it.id }.toHashSet()
        val merged = (persisted + liveSocket.filter { it.id !in seenIds }).map { raw ->
            val ext = metaMap[raw.id]
            val resolvedType = if (raw.messageType == "image" && raw.fileName == "__video_note__") "video_note" else raw.messageType
            val computedTags = if (raw.hashtags.isEmpty()) MadarUtilities.extractHashtags(raw.text) else raw.hashtags
            if (ext != null) {
                raw.copy(
                    messageType = resolvedType,
                    topicTag = raw.topicTag ?: ext.topicTag,
                    isSilent = raw.isSilent || ext.isSilent,
                    scheduledAtMillis = raw.scheduledAtMillis ?: ext.scheduledAtMillis,
                    messageEffect = raw.messageEffect ?: ext.messageEffect,
                    isViewOnce = raw.isViewOnce || ext.isViewOnce,
                    viewedBy = (raw.viewedBy + ext.viewedBy).distinct(),
                    isLiveLocation = raw.isLiveLocation || ext.isLiveLocation,
                    voiceTranscript = raw.voiceTranscript ?: ext.voiceTranscript,
                    hashtags = computedTags
                )
            } else {
                raw.copy(messageType = resolvedType, hashtags = computedTags)
            }
        }
        merged.sortedWith(
            compareBy<ChatMessage> {
                it.createdAt ?: Timestamp(Long.MAX_VALUE / 1000L, 0)
            }.thenBy { it.id }
        )
    }
        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing messages", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل الرسائل"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun joinSocketChat(displayName: String) {
        webSocketClient?.setActiveChat(chatId, currentUserId, displayName)
    }

    fun leaveSocketChat(displayName: String) {
        webSocketClient?.setActiveChat(null, currentUserId, displayName)
    }

    fun onComposerTextChanged(senderName: String, text: String) {
        val client = webSocketClient ?: return
        val now = System.currentTimeMillis()
        if (text.isNotBlank() && now - lastTypingSentMillis > 1200L) {
            lastTypingSentMillis = now
            client.sendTyping(chatId, currentUserId, senderName, isTyping = true)
        } else if (text.isBlank() && lastTypingSentMillis != 0L) {
            lastTypingSentMillis = 0L
            client.sendTyping(chatId, currentUserId, senderName, isTyping = false)
        }
    }

    fun setReplyTarget(message: ChatMessage?) {
        _replyingTo.value = message
    }

    fun markRead(chatThread: ChatThread, currentMessages: List<ChatMessage>, readReceiptsEnabled: Boolean) {
        viewModelScope.launch {
            repository.markChatRead(
                chat = chatThread,
                messages = currentMessages,
                updateReadReceipts = readReceiptsEnabled
            )
        }
    }

    fun sendText(chatThread: ChatThread, senderName: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val reply = _replyingTo.value
        _replyingTo.value = null
        val msgId = UUID.randomUUID().toString()
        lastTypingSentMillis = 0L
        webSocketClient?.sendTyping(chatThread.id, currentUserId, senderName, isTyping = false)
        webSocketClient?.sendTextMessage(
            chatId = chatThread.id,
            messageId = msgId,
            senderId = currentUserId,
            senderName = senderName,
            text = trimmed
        )
        viewModelScope.launch {
            repository.sendMessage(
                chat = chatThread,
                senderName = senderName,
                text = trimmed,
                replyTo = reply,
                customMessageId = msgId
            ).onFailure {
                _events.tryEmit(it.localizedMessage ?: "تعذر إرسال الرسالة")
            }
        }
    }

    fun sendImage(chatThread: ChatThread, senderName: String, caption: String, imageBase64: String) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "image",
                text = caption.trim(),
                imageBase64 = imageBase64
            )
        )
    }

    fun sendSticker(chatThread: ChatThread, senderName: String, stickerBase64: String, label: String = "") {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "sticker",
                text = label.trim(),
                imageBase64 = stickerBase64
            )
        )
    }

    fun sendAudio(chatThread: ChatThread, senderName: String, audioBase64: String, durationSec: Long) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "audio",
                audioBase64 = audioBase64,
                audioDurationSec = durationSec
            )
        )
    }

    fun sendPoll(chatThread: ChatThread, senderName: String, question: String, options: List<String>) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "poll",
                pollQuestion = question,
                pollOptions = options
            )
        )
    }

    fun sendFile(chatThread: ChatThread, senderName: String, fileName: String, sizeBytes: Long) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "file",
                fileName = fileName,
                fileSizeBytes = sizeBytes
            )
        )
    }

    fun sendLocation(chatThread: ChatThread, senderName: String, label: String, lat: Double?, lng: Double?) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "location",
                locationLabel = label,
                locationLat = lat,
                locationLng = lng
            )
        )
    }

    fun sendContactCard(chatThread: ChatThread, senderName: String, contactName: String, contactHandle: String) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "contact",
                sharedContactName = contactName,
                sharedContactHandle = contactHandle
            )
        )
    }

    fun sendMoodDelayedMessage(
        chatThread: ChatThread,
        senderName: String,
        text: String,
        moodCondition: String,
        delayMinutes: Int = 0,
        hideInVault: Boolean = false
    ) {
        val releaseAt = if (delayMinutes > 0) System.currentTimeMillis() + delayMinutes * 60_000L else null
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "mood_delayed",
                text = text,
                moodCondition = moodCondition,
                releaseAtMillis = releaseAt,
                initialVaultHidden = hideInVault
            )
        )
    }

    fun sendMultiEndingMessage(
        chatThread: ChatThread,
        senderName: String,
        introText: String,
        options: List<String>,
        outcomes: List<String>
    ) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "multi_ending",
                text = introText,
                endingOptions = options,
                endingOutcomes = outcomes
            )
        )
    }

    fun sendSequenceMessage(
        chatThread: ChatThread,
        senderName: String,
        title: String,
        steps: List<String>
    ) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "sequence",
                text = title.ifBlank { steps.firstOrNull().orEmpty() },
                sequenceSteps = steps
            )
        )
    }

    fun sendKeyLockedMessage(
        chatThread: ChatThread,
        senderName: String,
        secretText: String,
        hint: String,
        secretKey: String,
        isUrgent: Boolean = false,
        hideInVault: Boolean = false
    ) {
        val salt = SmartMessageCrypto.generateSaltHex()
        val hash = SmartMessageCrypto.hashSecretKey(salt, secretKey)
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "key_locked",
                text = secretText,
                lockHint = hint,
                lockKeySalt = salt,
                lockKeyHash = hash,
                isUrgentKey = isUrgent,
                initialVaultHidden = hideInVault
            )
        )
    }

    fun sendSubThreadMessage(
        chatThread: ChatThread,
        senderName: String,
        parentMessageId: String,
        text: String
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "text",
                text = clean,
                parentThreadId = parentMessageId
            )
        )
    }

    fun sendSpecialFlaggedText(
        chatThread: ChatThread,
        senderName: String,
        text: String,
        hideInVault: Boolean,
        isUrgent: Boolean
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "text",
                text = clean,
                initialVaultHidden = hideInVault,
                isUrgentKey = isUrgent
            )
        )
    }

    private fun sendRichDraft(chatThread: ChatThread, senderName: String, draft: MessageContentDraft) {
        if (_isSending.value) return
        val reply = _replyingTo.value
        viewModelScope.launch {
            _isSending.value = true
            repository.sendRichMessage(
                chat = chatThread,
                senderName = senderName,
                draft = draft,
                replyTo = reply
            ).onSuccess {
                _replyingTo.value = null
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "تعذر إرسال المحتوى")
            }
            _isSending.value = false
        }
    }

    fun forwardMessage(targetChat: ChatThread, senderName: String, source: ChatMessage) {
        viewModelScope.launch {
            val draft = MessageContentDraft(
                messageType = source.messageType,
                text = source.text,
                imageBase64 = source.imageBase64,
                audioBase64 = source.audioBase64,
                audioDurationSec = source.audioDurationSec,
                fileName = source.fileName,
                fileSizeBytes = source.fileSizeBytes,
                pollQuestion = source.pollQuestion,
                pollOptions = source.pollOptions,
                locationLabel = source.locationLabel,
                locationLat = source.locationLat,
                locationLng = source.locationLng,
                sharedContactName = source.sharedContactName,
                sharedContactHandle = source.sharedContactHandle,
                forwardedFromName = source.senderName
            )
            repository.sendRichMessage(targetChat, senderName, draft)
                .onSuccess { _events.tryEmit("تمت إعادة التوجيه بنجاح") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إعادة التوجيه") }
        }
    }

    fun editMessage(message: ChatMessage, newText: String) {
        viewModelScope.launch {
            repository.editMessage(chatId, message, newText)
                .onSuccess { _events.tryEmit("تم تعديل الرسالة") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تعديل الرسالة") }
        }
    }

    fun votePoll(message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(chatId, message, optionIndex)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تسجيل التصويت") }
        }
    }

    fun pinMessage(chatThread: ChatThread, message: ChatMessage?) {
        viewModelScope.launch {
            repository.pinChatMessage(chatThread, message)
                .onSuccess {
                    _events.tryEmit(if (message != null) "تم تثبيت الرسالة في المحادثة" else "تم إلغاء تثبيت الرسالة")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر التثبيت") }
        }
    }

    fun setDisappearingTimer(chatThread: ChatThread, seconds: Long) {
        viewModelScope.launch {
            repository.setChatDisappearingTimer(chatThread, seconds)
                .onSuccess { _events.tryEmit("تم تحديث مؤقت الاختفاء التلقائي") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث المؤقت") }
        }
    }

    fun addMembers(chatThread: ChatThread, contacts: List<Contact>) {
        viewModelScope.launch {
            repository.addMembersToChat(chatThread, contacts)
                .onSuccess { _events.tryEmit("تمت إضافة الأعضاء بنجاح") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إضافة الأعضاء") }
        }
    }

    fun clearChat(chatThread: ChatThread) {
        viewModelScope.launch {
            repository.clearChatMessages(chatThread)
                .onSuccess { _events.tryEmit("تم مسح سجل المحادثة") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر مسح المحادثة") }
        }
    }

    fun toggleReaction(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(chatId, message, emoji)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إضافة التفاعل") }
        }
    }

    fun toggleStar(message: ChatMessage) {
        viewModelScope.launch {
            repository.toggleStarMessage(chatId, message)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تمييز الرسالة") }
        }
    }

    fun unlockMoodMessage(message: ChatMessage) {
        val releaseAt = message.releaseAtMillis
        if (releaseAt != null && System.currentTimeMillis() < releaseAt) {
            val minsLeft = ((releaseAt - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
            _events.tryEmit("الرسالة مؤجلة حتى يكتمل الشرط الزمني (متبقٍ ~ $minsLeft دقيقة)")
            return
        }
        viewModelScope.launch {
            repository.unlockSmartMessage(chatId, message)
                .onSuccess { _events.tryEmit("تم فتح الرسالة الشعورية 💌") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر فتح الرسالة") }
        }
    }

    fun verifyAndUnlockKeyMessage(message: ChatMessage, enteredKey: String, onResult: (Boolean) -> Unit = {}) {
        val salt = message.lockKeySalt.orEmpty()
        val expectedHash = message.lockKeyHash.orEmpty()
        if (salt.isBlank() || expectedHash.isBlank() || !SmartMessageCrypto.verifySecretKey(salt, enteredKey, expectedHash)) {
            onResult(false)
            _events.tryEmit("المفتاح غير صحيح، راجع التلميح")
            return
        }
        viewModelScope.launch {
            repository.unlockSmartMessage(chatId, message)
                .onSuccess {
                    onResult(true)
                    _events.tryEmit("تم فتح الرسالة بالمفتاح 🔑")
                }
                .onFailure {
                    onResult(false)
                    _events.tryEmit(it.localizedMessage ?: "تعذر فتح الرسالة")
                }
        }
    }

    fun toggleVaultHidden(message: ChatMessage, hide: Boolean) {
        viewModelScope.launch {
            repository.toggleVaultHidden(chatId, message, hide)
                .onSuccess {
                    _events.tryEmit(if (hide) "تم نقل الرسالة إلى صندوق المخفية 🔐" else "تمت إعادة الرسالة للمحادثة")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث صندوق المخفية") }
        }
    }

    fun chooseMessageEnding(message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            repository.chooseMessageEnding(chatId, message, optionIndex)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر اختيار النهاية") }
        }
    }

    fun advanceMessageSequence(message: ChatMessage) {
        viewModelScope.launch {
            repository.advanceMessageSequence(chatId, message)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر عرض الخطوة التالية") }
        }
    }

    fun saveDraft(text: String) {
        val prefs = themePreferences ?: return
        viewModelScope.launch { prefs.setChatDraft(chatId, text) }
    }

    fun sendEnhancedText(
        chatThread: ChatThread,
        senderName: String,
        text: String,
        topicTag: String? = null,
        isSilent: Boolean = false,
        scheduledDelayMinutes: Int = 0,
        messageEffect: String? = null,
        isViewOnce: Boolean = false
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val scheduledAt = if (scheduledDelayMinutes > 0) System.currentTimeMillis() + scheduledDelayMinutes * 60_000L else null
        saveDraft("")
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "text",
                text = trimmed,
                topicTag = topicTag,
                isSilent = isSilent,
                scheduledAtMillis = scheduledAt,
                messageEffect = messageEffect,
                isViewOnce = isViewOnce
            )
        )
    }

    fun sendVideoNote(
        chatThread: ChatThread,
        senderName: String,
        caption: String,
        durationSec: Long,
        topicTag: String? = null
    ) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "video_note",
                text = caption.trim(),
                audioDurationSec = durationSec.coerceAtLeast(3L),
                topicTag = topicTag
            )
        )
    }

    fun sendLiveLocation(
        chatThread: ChatThread,
        senderName: String,
        label: String,
        lat: Double?,
        lng: Double?,
        isLive: Boolean = true
    ) {
        sendRichDraft(
            chatThread = chatThread,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = "location",
                locationLabel = label,
                locationLat = lat,
                locationLng = lng,
                isLiveLocation = isLive
            )
        )
    }

    fun markViewOnceViewed(message: ChatMessage) {
        viewModelScope.launch {
            repository.markViewOnceViewed(chatId, message)
                .onSuccess { _events.tryEmit("تم إخفاء رسالة العرض لمرة واحدة") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث حالة العرض") }
        }
    }

    fun addGroupTopic(topic: String) {
        val prefs = themePreferences ?: return
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            prefs.updateChatManagementMeta(chatId) { meta ->
                meta.copy(topics = (meta.topics + clean).distinct())
            }
            _events.tryEmit("تمت إضافة الموضوع #$clean")
        }
    }

    fun togglePinTopic(topic: String) {
        val prefs = themePreferences ?: return
        viewModelScope.launch {
            prefs.updateChatManagementMeta(chatId) { meta ->
                val pinned = if (topic in meta.pinnedTopics) meta.pinnedTopics.filterNot { it == topic } else (meta.pinnedTopics + topic).distinct()
                meta.copy(pinnedTopics = pinned)
            }
        }
    }

    fun toggleHideMembers(hide: Boolean) {
        val prefs = themePreferences ?: return
        viewModelScope.launch {
            prefs.updateChatManagementMeta(chatId) { it.copy(hideMemberList = hide) }
            _events.tryEmit(if (hide) "تم إخفاء قائمة الأعضاء" else "تم إظهار قائمة الأعضاء")
        }
    }

    fun updateMemberPermissions(canPost: Boolean, canInvite: Boolean) {
        val prefs = themePreferences ?: return
        viewModelScope.launch {
            prefs.updateChatManagementMeta(chatId) { it.copy(memberCanPost = canPost, memberCanInvite = canInvite) }
            _events.tryEmit("تم تحديث صلاحيات الأعضاء")
        }
    }

    fun updateWelcomeMessage(welcomeText: String) {
        val prefs = themePreferences ?: return
        viewModelScope.launch {
            prefs.updateChatManagementMeta(chatId) { it.copy(welcomeMessage = welcomeText) }
            _events.tryEmit("تم حفظ الرسالة الترحيبية")
        }
    }

    fun resolveJoinRequest(uid: String, approve: Boolean) {
        val prefs = themePreferences ?: return
        viewModelScope.launch {
            prefs.updateChatManagementMeta(chatId) { meta ->
                meta.copy(joinRequests = meta.joinRequests.filterNot { it == uid })
            }
            _events.tryEmit(if (approve) "تمت الموافقة على طلب الانضمام" else "تم رفض الطلب")
        }
    }

    fun createGroupEvent(title: String, desc: String, location: String) {
        val prefs = themePreferences ?: return
        viewModelScope.launch {
            prefs.addScheduledEvent(chatId, title, desc, location, System.currentTimeMillis() + 3_600_000L, currentUserId)
            _events.tryEmit("تمت جدولة الفعالية ✨")
        }
    }

    fun toggleEventRsvp(eventId: String) {
        val prefs = themePreferences ?: return
        viewModelScope.launch { prefs.toggleEventRsvp(eventId, currentUserId) }
    }

    fun runInlineBotCommand(chatThread: ChatThread, botHandle: String, command: String) {
        val botReply = MadarBotEngine.reply(botHandle, command)
        sendRichDraft(
            chatThread = chatThread,
            senderName = "@$botHandle",
            draft = MessageContentDraft(
                messageType = "text",
                text = "🤖 *@$botHandle*\n$botReply"
            )
        )
    }

    fun deleteForEveryone(message: ChatMessage) {
        viewModelScope.launch {
            repository.deleteMessageForEveryone(chatId, message)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر حذف الرسالة") }
        }
    }

    private companion object {
        const val TAG = "ChatDetailVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
