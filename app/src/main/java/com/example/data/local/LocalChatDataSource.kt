package com.example.data.local

import android.content.Context
import com.example.data.firebase.ChatDataSource
import com.example.data.firebase.MessageContentDraft
import com.example.data.model.CallRecord
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Contact
import com.example.data.model.StatusUpdate
import com.example.data.model.UserProfile
import com.example.data.network.WebSocketIncomingMessage
import com.example.data.preferences.ThemePreferences
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

/**
 * Device-local store used when the user registers directly with Name + Phone (+ Photo)
 * and communicates via direct WebSocket chat or local notes without requiring Google Play Services.
 */
class LocalChatDataSource(
    context: Context,
    private val themePreferences: ThemePreferences,
    initialProfile: UserProfile
) : ChatDataSource {

    override val isCloudBacked: Boolean = false

    private val prefs = context.applicationContext.getSharedPreferences(
        "watschat_local_${initialProfile.uid}",
        Context.MODE_PRIVATE
    )

    private val profileFlow = MutableStateFlow(initialProfile)
    private val contactsFlow = MutableStateFlow(loadContacts())
    private val chatsFlow = MutableStateFlow(loadChats())
    private val messagesFlow = MutableStateFlow(loadMessages())
    private val statusesFlow = MutableStateFlow(loadStatuses())
    private val callsFlow = MutableStateFlow(loadCalls())

    init {
        ensureDefaultRoomExists(initialProfile)
    }

    private fun ensureDefaultRoomExists(profile: UserProfile) {
        if (chatsFlow.value.isNotEmpty()) return
        val now = Timestamp.now()
        val selfChat = ChatThread(
            id = "self_${profile.uid}",
            chatType = "self",
            title = "الرسائل المحفوظة (ملاحظاتي)",
            description = "مساحتك السحابية والمحلية لحفظ الرسائل والملفات والصور",
            memberUids = listOf(profile.uid),
            memberNames = mapOf(profile.uid to profile.displayName.ifBlank { "أنا" }),
            createdBy = profile.uid,
            lastMessageText = "احفظ رسائلك وملاحظاتك المهمة هنا",
            lastMessageSenderId = profile.uid,
            lastMessageType = "system",
            lastMessageAt = now,
            unreadCounts = mapOf(profile.uid to 0L),
            createdAt = now,
            updatedAt = now
        )
        val wsRoom = ChatThread(
            id = "ws_room_general",
            chatType = "group",
            title = "غرفة WebSocket المباشرة",
            description = "غرفة دردشة فورية تدعم الصوت والصور والاستطلاعات والملفات",
            memberUids = listOf(profile.uid),
            memberNames = mapOf(profile.uid to profile.displayName.ifBlank { "أنا" }),
            createdBy = profile.uid,
            lastMessageText = "اتصل بخادم WebSocket أو جرّب جميع ميزات واتساب وتيليجرام هنا",
            lastMessageSenderId = profile.uid,
            lastMessageType = "system",
            lastMessageAt = now,
            unreadCounts = mapOf(profile.uid to 0L),
            createdAt = now,
            updatedAt = now
        )
        val defaultChannel = ChatThread(
            id = "ch_watsgram_updates",
            chatType = "channel",
            title = "قناة إعلانات واتس غرام",
            description = "قناة بث رسمية للأخبار والملصقات والاستطلاعات",
            memberUids = listOf(profile.uid),
            memberNames = mapOf(profile.uid to profile.displayName.ifBlank { "أنا" }),
            createdBy = profile.uid,
            lastMessageText = "مرحباً بك في قناتك الجديدة! يمكنك نشر الرسائل والاستطلاعات هنا",
            lastMessageSenderId = profile.uid,
            lastMessageType = "system",
            lastMessageAt = now,
            unreadCounts = mapOf(profile.uid to 0L),
            createdAt = now,
            updatedAt = now
        )
        chatsFlow.value = listOf(wsRoom, selfChat, defaultChannel)
        persistChats()
    }

    override fun observeUserProfile(userId: String): Flow<UserProfile?> = profileFlow

    override fun observeContacts(userId: String): Flow<List<Contact>> =
        contactsFlow.map { list -> list.sortedBy { it.displayName.lowercase() } }

    override fun observeChats(userId: String): Flow<List<ChatThread>> =
        chatsFlow.map { list ->
            list.sortedWith(
                compareByDescending<ChatThread> { userId in it.pinnedBy }
                    .thenByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) }
            )
        }

    override fun observeChat(userId: String, chatId: String): Flow<ChatThread?> =
        chatsFlow.map { list -> list.firstOrNull { it.id == chatId } }

    override fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> =
        messagesFlow.map { map ->
            val nowMs = System.currentTimeMillis()
            map[chatId].orEmpty()
                .filter { it.expiresAtMillis == null || it.expiresAtMillis > nowMs }
                .sortedWith(
                    compareBy<ChatMessage> { it.createdAt ?: Timestamp(0, 0) }.thenBy { it.id }
                )
        }

    override fun observeStatuses(userId: String): Flow<List<StatusUpdate>> =
        statusesFlow.map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    override fun observeCalls(userId: String): Flow<List<CallRecord>> =
        callsFlow.map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    override suspend fun ensureUserInitialized(): Result<UserProfile> {
        val current = profileFlow.value.copy(online = true)
        profileFlow.value = current
        themePreferences.saveLocalSession(current)
        return Result.success(current)
    }

    override suspend fun updatePresence(online: Boolean): Result<Unit> {
        val updated = profileFlow.value.copy(online = online)
        profileFlow.value = updated
        themePreferences.saveLocalSession(updated)
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        currentProfile: UserProfile,
        displayName: String,
        about: String,
        requestedHandle: String,
        photoBase64: String?
    ): Result<Unit> {
        val cleanName = displayName.trim().take(80)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("الاسم لا يمكن أن يكون فارغاً"))
        }
        val cleanAbout = about.trim().take(160)
        val cleanHandle = requestedHandle.trim().lowercase().removePrefix("@")
        if (!HANDLE_REGEX.matches(cleanHandle)) {
            return Result.failure(
                IllegalArgumentException("المعرّف يجب أن يكون من 3 إلى 30 حرفاً إنجليزياً صغيراً أو أرقام أو _")
            )
        }
        val normalizedPhoto = photoBase64?.takeIf { it.isNotBlank() && it.length <= 65_000 }
        val updated = currentProfile.copy(
            displayName = cleanName,
            about = cleanAbout,
            handle = cleanHandle,
            photoBase64 = normalizedPhoto
        )
        profileFlow.value = updated
        themePreferences.saveLocalSession(updated)
        return Result.success(Unit)
    }

    override suspend fun addContactByHandle(rawHandle: String): Result<Contact> {
        val clean = rawHandle.trim().lowercase().removePrefix("@")
        if (!HANDLE_REGEX.matches(clean)) {
            return Result.failure(
                IllegalArgumentException("أدخل معرّفاً صحيحاً (3 إلى 30 حرفاً إنجليزياً أو رقماً أو _)")
            )
        }
        val uid = "ws_peer_$clean"
        val displayName = clean.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
        val contact = Contact(
            id = uid,
            contactUid = uid,
            handle = clean,
            displayName = displayName,
            about = "متاح للدردشة الفورية عبر WebSocket",
            blocked = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        contactsFlow.value = contactsFlow.value.filter { it.id != uid } + contact
        persistContacts()
        return Result.success(contact)
    }

    override suspend fun toggleBlockContact(contactId: String, blocked: Boolean): Result<Unit> {
        contactsFlow.value = contactsFlow.value.map {
            if (it.id == contactId) it.copy(blocked = blocked, updatedAt = Timestamp.now()) else it
        }
        persistContacts()
        return Result.success(Unit)
    }

    override suspend fun deleteContact(contactId: String): Result<Unit> {
        contactsFlow.value = contactsFlow.value.filterNot { it.id == contactId }
        persistContacts()
        return Result.success(Unit)
    }

    override suspend fun getOrCreateSelfChat(userProfile: UserProfile): Result<String> {
        val chatId = "self_${userProfile.uid}"
        if (chatsFlow.value.none { it.id == chatId }) {
            val now = Timestamp.now()
            val chat = ChatThread(
                id = chatId,
                chatType = "self",
                title = "الرسائل المحفوظة (ملاحظاتي)",
                description = "مساحتك الخاصة لحفظ الملاحظات والملفات والروابط",
                memberUids = listOf(userProfile.uid),
                memberNames = mapOf(userProfile.uid to userProfile.displayName.ifBlank { "أنا" }),
                createdBy = userProfile.uid,
                lastMessageText = "مساحتك الخاصة لحفظ الملاحظات والصور والروابط",
                lastMessageSenderId = userProfile.uid,
                lastMessageType = "system",
                lastMessageAt = now,
                unreadCounts = mapOf(userProfile.uid to 0L),
                createdAt = now,
                updatedAt = now
            )
            chatsFlow.value = chatsFlow.value + chat
            persistChats()
        }
        return Result.success(chatId)
    }

    override suspend fun getOrCreateDirectChat(
        userProfile: UserProfile,
        contact: Contact
    ): Result<String> {
        val pair = listOf(userProfile.uid, contact.contactUid).sorted()
        val chatId = "dm_${pair[0]}_${pair[1]}"
        if (chatsFlow.value.none { it.id == chatId }) {
            val now = Timestamp.now()
            val chat = ChatThread(
                id = chatId,
                chatType = "direct",
                memberUids = listOf(userProfile.uid, contact.contactUid),
                memberNames = mapOf(
                    userProfile.uid to userProfile.displayName.ifBlank { "أنا" },
                    contact.contactUid to contact.displayName
                ),
                createdBy = userProfile.uid,
                lastMessageText = "بدأت المحادثة",
                lastMessageSenderId = userProfile.uid,
                lastMessageType = "system",
                lastMessageAt = now,
                unreadCounts = mapOf(userProfile.uid to 0L, contact.contactUid to 0L),
                createdAt = now,
                updatedAt = now
            )
            chatsFlow.value = chatsFlow.value + chat
            persistChats()
        }
        return Result.success(chatId)
    }

    override suspend fun createSecretChat(
        userProfile: UserProfile,
        contact: Contact,
        disappearingSeconds: Long
    ): Result<String> {
        val now = Timestamp.now()
        val chatId = "sec_${UUID.randomUUID().toString().take(12)}"
        val safeTimer = disappearingSeconds.coerceIn(10L, 604800L)
        val chat = ChatThread(
            id = chatId,
            chatType = "secret",
            title = contact.displayName,
            description = "محادثة سرية ذاتية الاختفاء",
            memberUids = listOf(userProfile.uid, contact.contactUid),
            memberNames = mapOf(
                userProfile.uid to userProfile.displayName.ifBlank { "أنا" },
                contact.contactUid to contact.displayName
            ),
            createdBy = userProfile.uid,
            lastMessageText = "🔒 بدأت المحادثة السرية (اختفاء تلقائي)",
            lastMessageSenderId = userProfile.uid,
            lastMessageType = "system",
            lastMessageAt = now,
            unreadCounts = mapOf(userProfile.uid to 0L, contact.contactUid to 0L),
            disappearingSeconds = safeTimer,
            createdAt = now,
            updatedAt = now
        )
        chatsFlow.value = listOf(chat) + chatsFlow.value
        persistChats()
        return Result.success(chatId)
    }

    override suspend fun createGroupChat(
        userProfile: UserProfile,
        title: String,
        selectedContacts: List<Contact>,
        description: String
    ): Result<String> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("أدخل اسم المجموعة"))
        val now = Timestamp.now()
        val chatId = "grp_${UUID.randomUUID().toString().take(12)}"
        val memberUids = (listOf(userProfile.uid) + selectedContacts.map { it.contactUid }).distinct()
        val memberNames = buildMap {
            put(userProfile.uid, userProfile.displayName.ifBlank { "أنا" })
            selectedContacts.forEach { put(it.contactUid, it.displayName) }
        }
        val chat = ChatThread(
            id = chatId,
            chatType = "group",
            title = cleanTitle,
            description = description.trim().take(300),
            memberUids = memberUids,
            memberNames = memberNames,
            createdBy = userProfile.uid,
            lastMessageText = "أنشأ ${userProfile.displayName} المجموعة",
            lastMessageSenderId = userProfile.uid,
            lastMessageType = "system",
            lastMessageAt = now,
            unreadCounts = memberUids.associateWith { 0L },
            createdAt = now,
            updatedAt = now
        )
        chatsFlow.value = listOf(chat) + chatsFlow.value
        persistChats()
        return Result.success(chatId)
    }

    override suspend fun createChannelChat(
        userProfile: UserProfile,
        title: String,
        description: String,
        subscribers: List<Contact>
    ): Result<String> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("أدخل اسم القناة"))
        val now = Timestamp.now()
        val chatId = "ch_${UUID.randomUUID().toString().take(12)}"
        val memberUids = (listOf(userProfile.uid) + subscribers.map { it.contactUid }).distinct()
        val memberNames = buildMap {
            put(userProfile.uid, userProfile.displayName.ifBlank { "أنا" })
            subscribers.forEach { put(it.contactUid, it.displayName) }
        }
        val chat = ChatThread(
            id = chatId,
            chatType = "channel",
            title = cleanTitle,
            description = description.trim().take(300),
            memberUids = memberUids,
            memberNames = memberNames,
            createdBy = userProfile.uid,
            lastMessageText = "تم إنشاء قناة \"$cleanTitle\"",
            lastMessageSenderId = userProfile.uid,
            lastMessageType = "system",
            lastMessageAt = now,
            unreadCounts = memberUids.associateWith { 0L },
            createdAt = now,
            updatedAt = now
        )
        chatsFlow.value = listOf(chat) + chatsFlow.value
        persistChats()
        return Result.success(chatId)
    }

    override suspend fun addMembersToChat(chat: ChatThread, newContacts: List<Contact>): Result<Unit> {
        if (newContacts.isEmpty()) return Result.success(Unit)
        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id != chat.id) item else {
                val updatedUids = (item.memberUids + newContacts.map { it.contactUid }).distinct().take(25)
                val updatedNames = item.memberNames.toMutableMap().apply {
                    newContacts.forEach { put(it.contactUid, it.displayName) }
                }
                item.copy(
                    memberUids = updatedUids,
                    memberNames = updatedNames,
                    updatedAt = Timestamp.now()
                )
            }
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun updateChatMetadata(
        chat: ChatThread,
        title: String,
        description: String,
        disappearingSeconds: Long
    ): Result<Unit> {
        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id != chat.id) item else item.copy(
                title = title.trim().take(80),
                description = description.trim().take(300),
                disappearingSeconds = disappearingSeconds.coerceIn(0L, 604800L),
                updatedAt = Timestamp.now()
            )
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun setChatDisappearingTimer(chat: ChatThread, seconds: Long): Result<Unit> {
        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id != chat.id) item else item.copy(
                disappearingSeconds = seconds.coerceIn(0L, 604800L),
                updatedAt = Timestamp.now()
            )
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun pinChatMessage(chat: ChatThread, message: ChatMessage?): Result<Unit> {
        val snippet = message?.let {
            when {
                it.text.isNotBlank() -> it.text.take(180)
                !it.pollQuestion.isNullOrBlank() -> "📊 ${it.pollQuestion}"
                !it.audioBase64.isNullOrBlank() -> "🎤 رسالة صوتية"
                !it.fileName.isNullOrBlank() -> "📎 ${it.fileName}"
                !it.imageBase64.isNullOrBlank() -> "📷 صورة"
                else -> "رسالة مثبّتة"
            }
        }
        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id != chat.id) item else item.copy(
                pinnedMessageId = message?.id,
                pinnedMessageText = snippet,
                updatedAt = Timestamp.now()
            )
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun clearChatMessages(chat: ChatThread): Result<Unit> {
        val map = messagesFlow.value.toMutableMap()
        map[chat.id] = emptyList()
        messagesFlow.value = map
        persistMessages()

        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id != chat.id) item else item.copy(
                lastMessageText = "تم مسح سجل الدردشة",
                lastMessageType = "system",
                pinnedMessageId = null,
                pinnedMessageText = null,
                updatedAt = Timestamp.now()
            )
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun toggleChatFlag(chat: ChatThread, field: String, enabled: Boolean): Result<Unit> {
        val uid = profileFlow.value.uid
        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id != chat.id) item else {
                val updateList: (List<String>) -> List<String> = { list ->
                    if (enabled) (list + uid).distinct() else list.filterNot { it == uid }
                }
                when (field) {
                    "pinnedBy" -> item.copy(pinnedBy = updateList(item.pinnedBy))
                    "mutedBy" -> item.copy(mutedBy = updateList(item.mutedBy))
                    "archivedBy" -> item.copy(archivedBy = updateList(item.archivedBy))
                    else -> item
                }
            }
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun markChatRead(
        chat: ChatThread,
        messages: List<ChatMessage>,
        updateReadReceipts: Boolean
    ): Result<Unit> {
        val uid = profileFlow.value.uid
        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id == chat.id) {
                val counts = item.unreadCounts.toMutableMap().apply { put(uid, 0L) }
                item.copy(unreadCounts = counts)
            } else item
        }
        persistChats()
        return Result.success(Unit)
    }

    override suspend fun sendMessage(
        chat: ChatThread,
        senderName: String,
        text: String,
        imageBase64: String?,
        replyTo: ChatMessage?,
        customMessageId: String?
    ): Result<Unit> {
        return sendRichMessage(
            chat = chat,
            senderName = senderName,
            draft = MessageContentDraft(
                messageType = if (!imageBase64.isNullOrBlank()) "image" else "text",
                text = text,
                imageBase64 = imageBase64
            ),
            replyTo = replyTo,
            customMessageId = customMessageId
        )
    }

    override suspend fun sendRichMessage(
        chat: ChatThread,
        senderName: String,
        draft: MessageContentDraft,
        replyTo: ChatMessage?,
        customMessageId: String?
    ): Result<Unit> {
        val uid = profileFlow.value.uid
        val cleanText = draft.text.trim().take(4000)
        val cleanImage = draft.imageBase64?.takeIf { it.isNotBlank() && it.length <= 120_000 }
        val cleanAudio = draft.audioBase64?.takeIf { it.isNotBlank() && it.length <= 180_000 }
        val cleanFile = draft.fileName?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
        val cleanPollQ = draft.pollQuestion?.trim()?.take(250)?.takeIf { it.isNotEmpty() }
        val cleanPollOpts = draft.pollOptions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(10)
        val cleanLocLabel = draft.locationLabel?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
        val cleanContactName = draft.sharedContactName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
        val cleanContactHandle = draft.sharedContactHandle?.trim()?.take(35)?.takeIf { it.isNotEmpty() }

        val msgType = when {
            draft.messageType == "sticker" && cleanImage != null -> "sticker"
            cleanPollQ != null && cleanPollOpts.size >= 2 -> "poll"
            cleanAudio != null -> "audio"
            cleanFile != null -> "file"
            cleanLocLabel != null -> "location"
            cleanContactName != null -> "contact"
            cleanImage != null -> "image"
            else -> "text"
        }

        if (msgType == "text" && cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("الرسالة فارغة"))
        }

        val msgId = customMessageId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val now = Timestamp.now()
        val expiresAt = if (chat.disappearingSeconds > 0L) {
            System.currentTimeMillis() + chat.disappearingSeconds * 1000L
        } else null

        val previewText = when (msgType) {
            "sticker" -> if (cleanText.isNotEmpty()) "✨ ملصق: $cleanText" else "✨ ملصق"
            "poll" -> "📊 استطلاع: $cleanPollQ"
            "audio" -> "🎤 رسالة صوتية (${draft.audioDurationSec} ث)"
            "file" -> "📎 ملف: $cleanFile"
            "location" -> "📍 موقع: $cleanLocLabel"
            "contact" -> "👤 جهة اتصال: $cleanContactName"
            "image" -> if (cleanText.isNotEmpty()) "📷 $cleanText" else "📷 صورة"
            else -> cleanText
        }.take(500)

        val msg = ChatMessage(
            id = msgId,
            chatId = chat.id,
            senderId = uid,
            senderName = senderName.trim().take(80).ifEmpty { "أنا" },
            memberUids = chat.memberUids,
            messageType = msgType,
            text = cleanText,
            imageBase64 = cleanImage,
            audioBase64 = cleanAudio,
            audioDurationSec = draft.audioDurationSec.coerceIn(0L, 300L),
            fileName = cleanFile,
            fileSizeBytes = draft.fileSizeBytes.coerceAtLeast(0L),
            pollQuestion = cleanPollQ,
            pollOptions = cleanPollOpts,
            locationLabel = cleanLocLabel,
            locationLat = draft.locationLat,
            locationLng = draft.locationLng,
            sharedContactName = cleanContactName,
            sharedContactHandle = cleanContactHandle,
            forwardedFromName = draft.forwardedFromName?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
            expiresAtMillis = expiresAt,
            replyToMessageId = replyTo?.id,
            replyToSenderName = replyTo?.senderName,
            replyToText = replyTo?.let {
                when {
                    it.deleted -> "تم حذف هذه الرسالة"
                    it.text.isNotBlank() -> it.text.take(300)
                    !it.pollQuestion.isNullOrBlank() -> "📊 ${it.pollQuestion}"
                    !it.audioBase64.isNullOrBlank() -> "🎤 رسالة صوتية"
                    !it.fileName.isNullOrBlank() -> "📎 ${it.fileName}"
                    else -> "📷 صورة"
                }
            },
            readBy = listOf(uid),
            createdAt = now,
            updatedAt = now,
            isPendingWrite = false
        )

        val currentMap = messagesFlow.value.toMutableMap()
        val existingList = currentMap[chat.id].orEmpty()
        if (existingList.none { it.id == msgId }) {
            currentMap[chat.id] = existingList + msg
            messagesFlow.value = currentMap
            persistMessages()
        }

        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id == chat.id) {
                item.copy(
                    lastMessageText = previewText,
                    lastMessageSenderId = uid,
                    lastMessageType = msgType,
                    lastMessageAt = now,
                    updatedAt = now
                )
            } else item
        }
        persistChats()
        return Result.success(Unit)
    }

    fun recordIncomingWebSocketMessage(incoming: WebSocketIncomingMessage) {
        val currentMap = messagesFlow.value.toMutableMap()
        val existing = currentMap[incoming.chatId].orEmpty()
        if (existing.any { it.id == incoming.id }) return
        val ts = Timestamp(Date(incoming.timestampMillis))
        val msg = ChatMessage(
            id = incoming.id,
            chatId = incoming.chatId,
            senderId = incoming.senderId,
            senderName = incoming.senderName,
            memberUids = listOf(profileFlow.value.uid, incoming.senderId).distinct(),
            messageType = "text",
            text = incoming.text,
            readBy = listOf(incoming.senderId),
            createdAt = ts,
            updatedAt = ts
        )
        currentMap[incoming.chatId] = existing + msg
        messagesFlow.value = currentMap
        persistMessages()

        chatsFlow.value = chatsFlow.value.map { item ->
            if (item.id == incoming.chatId) {
                item.copy(
                    lastMessageText = incoming.text.take(500),
                    lastMessageSenderId = incoming.senderId,
                    lastMessageType = "text",
                    lastMessageAt = ts,
                    updatedAt = ts
                )
            } else item
        }
        persistChats()
    }

    override suspend fun editMessage(chatId: String, message: ChatMessage, newText: String): Result<Unit> {
        val clean = newText.trim().take(4000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("أدخل نصاً صالحاً"))
        val currentMap = messagesFlow.value.toMutableMap()
        currentMap[chatId] = currentMap[chatId].orEmpty().map { msg ->
            if (msg.id != message.id) msg else msg.copy(text = clean, edited = true, updatedAt = Timestamp.now())
        }
        messagesFlow.value = currentMap
        persistMessages()
        return Result.success(Unit)
    }

    override suspend fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val uid = profileFlow.value.uid
        if (optionIndex !in message.pollOptions.indices) return Result.success(Unit)
        val currentMap = messagesFlow.value.toMutableMap()
        currentMap[chatId] = currentMap[chatId].orEmpty().map { msg ->
            if (msg.id != message.id) msg else {
                val updated = msg.pollVotes.toMutableMap().apply {
                    put(uid, optionIndex.toLong())
                }
                msg.copy(pollVotes = updated, updatedAt = Timestamp.now())
            }
        }
        messagesFlow.value = currentMap
        persistMessages()
        return Result.success(Unit)
    }

    override suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val uid = profileFlow.value.uid
        val currentMap = messagesFlow.value.toMutableMap()
        currentMap[chatId] = currentMap[chatId].orEmpty().map { msg ->
            if (msg.id != message.id) msg else {
                val updated = msg.reactions.toMutableMap()
                if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
                msg.copy(reactions = updated)
            }
        }
        messagesFlow.value = currentMap
        persistMessages()
        return Result.success(Unit)
    }

    override suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit> {
        val uid = profileFlow.value.uid
        val currentMap = messagesFlow.value.toMutableMap()
        currentMap[chatId] = currentMap[chatId].orEmpty().map { msg ->
            if (msg.id != message.id) msg else {
                val updated = if (uid in msg.starredBy) msg.starredBy - uid else (msg.starredBy + uid).distinct()
                msg.copy(starredBy = updated)
            }
        }
        messagesFlow.value = currentMap
        persistMessages()
        return Result.success(Unit)
    }

    override suspend fun deleteMessageForEveryone(chatId: String, message: ChatMessage): Result<Unit> {
        val currentMap = messagesFlow.value.toMutableMap()
        currentMap[chatId] = currentMap[chatId].orEmpty().map { msg ->
            if (msg.id != message.id) msg else msg.copy(text = "تم حذف هذه الرسالة", deleted = true)
        }
        messagesFlow.value = currentMap
        persistMessages()
        return Result.success(Unit)
    }

    override suspend fun postStatus(
        userProfile: UserProfile,
        text: String,
        backgroundColorHex: String,
        contacts: List<Contact>
    ): Result<Unit> = postRichStatus(
        userProfile = userProfile,
        text = text,
        backgroundColorHex = backgroundColorHex,
        contacts = contacts,
        mediaType = "text",
        mediaBase64 = null,
        videoUri = null
    )

    override suspend fun postRichStatus(
        userProfile: UserProfile,
        text: String,
        backgroundColorHex: String,
        contacts: List<Contact>,
        mediaType: String,
        mediaBase64: String?,
        videoUri: String?
    ): Result<Unit> {
        val cleanMediaType = when (mediaType) {
            "image", "video" -> mediaType
            else -> "text"
        }
        val cleanMedia = mediaBase64?.takeIf { it.isNotBlank() && it.length <= 120_000 }
        val cleanVideo = videoUri?.takeIf { it.isNotBlank() }?.take(600)
        val fallbackText = when (cleanMediaType) {
            "video" -> "🎥 حالة فيديو"
            "image" -> "📷 حالة صورة"
            else -> ""
        }
        val cleanText = text.trim().take(500).ifEmpty { fallbackText }
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("أدخل نص الحالة أو اختر وسائط"))
        val status = StatusUpdate(
            id = "st_${UUID.randomUUID().toString().take(10)}",
            userId = userProfile.uid,
            authorName = userProfile.displayName.ifBlank { "أنا" },
            authorPhotoUrl = userProfile.photoUrl,
            mediaType = cleanMediaType,
            mediaBase64 = cleanMedia,
            videoUri = cleanVideo,
            text = cleanText,
            backgroundColorHex = backgroundColorHex,
            viewerUids = listOf(userProfile.uid),
            seenBy = listOf(userProfile.uid),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        statusesFlow.value = listOf(status) + statusesFlow.value
        persistStatuses()
        return Result.success(Unit)
    }

    override suspend fun markStatusSeen(status: StatusUpdate): Result<Unit> {
        val uid = profileFlow.value.uid
        statusesFlow.value = statusesFlow.value.map {
            if (it.id == status.id && uid !in it.seenBy) it.copy(seenBy = it.seenBy + uid) else it
        }
        persistStatuses()
        return Result.success(Unit)
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> {
        statusesFlow.value = statusesFlow.value.filterNot { it.id == statusId }
        persistStatuses()
        return Result.success(Unit)
    }

    override suspend fun startCall(
        callerProfile: UserProfile,
        receiverUid: String,
        receiverName: String,
        callType: String
    ): Result<CallRecord> {
        val call = CallRecord(
            id = "call_${UUID.randomUUID().toString().take(10)}",
            callerId = callerProfile.uid,
            callerName = callerProfile.displayName.ifBlank { "أنا" },
            receiverId = receiverUid,
            receiverName = receiverName.ifBlank { "مستخدم" },
            memberUids = listOf(callerProfile.uid, receiverUid).distinct(),
            callType = if (callType == "video") "video" else "voice",
            status = "connected",
            durationSeconds = 0L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        callsFlow.value = listOf(call) + callsFlow.value
        persistCalls()
        return Result.success(call)
    }

    override suspend fun endCall(callId: String, durationSeconds: Long): Result<Unit> {
        callsFlow.value = callsFlow.value.map {
            if (it.id == callId) it.copy(status = "ended", durationSeconds = durationSeconds) else it
        }
        persistCalls()
        return Result.success(Unit)
    }

    override suspend fun deleteCall(callId: String): Result<Unit> {
        callsFlow.value = callsFlow.value.filterNot { it.id == callId }
        persistCalls()
        return Result.success(Unit)
    }

    // --- JSON PERSISTENCE ---

    private fun loadContacts(): List<Contact> {
        val raw = prefs.getString("contacts", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Contact(
                    id = o.optString("id"),
                    contactUid = o.optString("contactUid"),
                    handle = o.optString("handle"),
                    displayName = o.optString("displayName"),
                    about = o.optString("about"),
                    photoBase64 = o.optString("photoBase64").takeIf { it.isNotBlank() },
                    blocked = o.optBoolean("blocked", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistContacts() {
        val arr = JSONArray()
        contactsFlow.value.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("contactUid", c.contactUid)
                put("handle", c.handle)
                put("displayName", c.displayName)
                put("about", c.about)
                put("photoBase64", c.photoBase64.orEmpty())
                put("blocked", c.blocked)
            })
        }
        prefs.edit().putString("contacts", arr.toString()).apply()
    }

    private fun loadChats(): List<ChatThread> {
        val raw = prefs.getString("chats", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val memberUids = jsonArrayToList(o.optJSONArray("memberUids"))
                val memberNamesObj = o.optJSONObject("memberNames")
                val memberNames = buildMap {
                    memberNamesObj?.keys()?.forEach { k -> put(k, memberNamesObj.optString(k)) }
                }
                val ts = o.optLong("lastMessageAt", System.currentTimeMillis())
                ChatThread(
                    id = o.optString("id"),
                    chatType = o.optString("chatType", "direct"),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    memberUids = memberUids,
                    memberNames = memberNames,
                    createdBy = o.optString("createdBy"),
                    lastMessageText = o.optString("lastMessageText"),
                    lastMessageSenderId = o.optString("lastMessageSenderId"),
                    lastMessageType = o.optString("lastMessageType", "text"),
                    lastMessageAt = Timestamp(Date(ts)),
                    pinnedBy = jsonArrayToList(o.optJSONArray("pinnedBy")),
                    mutedBy = jsonArrayToList(o.optJSONArray("mutedBy")),
                    archivedBy = jsonArrayToList(o.optJSONArray("archivedBy")),
                    pinnedMessageId = o.optString("pinnedMessageId").takeIf { it.isNotBlank() },
                    pinnedMessageText = o.optString("pinnedMessageText").takeIf { it.isNotBlank() },
                    disappearingSeconds = o.optLong("disappearingSeconds", 0L),
                    createdAt = Timestamp(Date(o.optLong("createdAt", ts)))
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistChats() {
        val arr = JSONArray()
        chatsFlow.value.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("chatType", c.chatType)
                put("title", c.title)
                put("description", c.description)
                put("memberUids", JSONArray(c.memberUids))
                put("memberNames", JSONObject(c.memberNames))
                put("createdBy", c.createdBy)
                put("lastMessageText", c.lastMessageText)
                put("lastMessageSenderId", c.lastMessageSenderId)
                put("lastMessageType", c.lastMessageType)
                put("lastMessageAt", c.lastMessageAt?.toDate()?.time ?: System.currentTimeMillis())
                put("pinnedBy", JSONArray(c.pinnedBy))
                put("mutedBy", JSONArray(c.mutedBy))
                put("archivedBy", JSONArray(c.archivedBy))
                put("pinnedMessageId", c.pinnedMessageId.orEmpty())
                put("pinnedMessageText", c.pinnedMessageText.orEmpty())
                put("disappearingSeconds", c.disappearingSeconds)
                put("createdAt", c.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString("chats", arr.toString()).apply()
    }

    private fun loadMessages(): Map<String, List<ChatMessage>> {
        val raw = prefs.getString("messages", null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { chatId ->
                    val arr = root.getJSONArray(chatId)
                    put(chatId, List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        val ts = Timestamp(Date(o.optLong("createdAt", System.currentTimeMillis())))
                        val pollVotesObj = o.optJSONObject("pollVotes")
                        val pollVotes = buildMap {
                            pollVotesObj?.keys()?.forEach { k -> put(k, pollVotesObj.optLong(k, 0L)) }
                        }
                        val reactionsObj = o.optJSONObject("reactions")
                        val reactions = buildMap {
                            reactionsObj?.keys()?.forEach { k -> put(k, reactionsObj.optString(k)) }
                        }
                        ChatMessage(
                            id = o.optString("id"),
                            chatId = chatId,
                            senderId = o.optString("senderId"),
                            senderName = o.optString("senderName"),
                            memberUids = jsonArrayToList(o.optJSONArray("memberUids")),
                            messageType = o.optString("messageType", "text"),
                            text = o.optString("text"),
                            imageBase64 = o.optString("imageBase64").takeIf { it.isNotBlank() },
                            audioBase64 = o.optString("audioBase64").takeIf { it.isNotBlank() },
                            audioDurationSec = o.optLong("audioDurationSec", 0L),
                            fileName = o.optString("fileName").takeIf { it.isNotBlank() },
                            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                            pollQuestion = o.optString("pollQuestion").takeIf { it.isNotBlank() },
                            pollOptions = jsonArrayToList(o.optJSONArray("pollOptions")),
                            pollVotes = pollVotes,
                            locationLabel = o.optString("locationLabel").takeIf { it.isNotBlank() },
                            locationLat = if (o.has("locationLat")) o.optDouble("locationLat") else null,
                            locationLng = if (o.has("locationLng")) o.optDouble("locationLng") else null,
                            sharedContactName = o.optString("sharedContactName").takeIf { it.isNotBlank() },
                            sharedContactHandle = o.optString("sharedContactHandle").takeIf { it.isNotBlank() },
                            forwardedFromName = o.optString("forwardedFromName").takeIf { it.isNotBlank() },
                            edited = o.optBoolean("edited", false),
                            expiresAtMillis = o.optLong("expiresAtMillis", -1L).takeIf { it > 0L },
                            replyToMessageId = o.optString("replyToMessageId").takeIf { it.isNotBlank() },
                            replyToSenderName = o.optString("replyToSenderName").takeIf { it.isNotBlank() },
                            replyToText = o.optString("replyToText").takeIf { it.isNotBlank() },
                            reactions = reactions,
                            readBy = jsonArrayToList(o.optJSONArray("readBy")),
                            starredBy = jsonArrayToList(o.optJSONArray("starredBy")),
                            deleted = o.optBoolean("deleted", false),
                            createdAt = ts,
                            updatedAt = ts
                        )
                    })
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistMessages() {
        val root = JSONObject()
        messagesFlow.value.forEach { (chatId, list) ->
            val arr = JSONArray()
            list.takeLast(200).forEach { m ->
                arr.put(JSONObject().apply {
                    put("id", m.id)
                    put("senderId", m.senderId)
                    put("senderName", m.senderName)
                    put("memberUids", JSONArray(m.memberUids))
                    put("messageType", m.messageType)
                    put("text", m.text)
                    put("imageBase64", m.imageBase64.orEmpty())
                    put("audioBase64", m.audioBase64.orEmpty())
                    put("audioDurationSec", m.audioDurationSec)
                    put("fileName", m.fileName.orEmpty())
                    put("fileSizeBytes", m.fileSizeBytes)
                    put("pollQuestion", m.pollQuestion.orEmpty())
                    put("pollOptions", JSONArray(m.pollOptions))
                    put("pollVotes", JSONObject(m.pollVotes))
                    put("locationLabel", m.locationLabel.orEmpty())
                    m.locationLat?.let { put("locationLat", it) }
                    m.locationLng?.let { put("locationLng", it) }
                    put("sharedContactName", m.sharedContactName.orEmpty())
                    put("sharedContactHandle", m.sharedContactHandle.orEmpty())
                    put("forwardedFromName", m.forwardedFromName.orEmpty())
                    put("edited", m.edited)
                    m.expiresAtMillis?.let { put("expiresAtMillis", it) }
                    put("replyToMessageId", m.replyToMessageId.orEmpty())
                    put("replyToSenderName", m.replyToSenderName.orEmpty())
                    put("replyToText", m.replyToText.orEmpty())
                    put("reactions", JSONObject(m.reactions))
                    put("readBy", JSONArray(m.readBy))
                    put("starredBy", JSONArray(m.starredBy))
                    put("deleted", m.deleted)
                    put("createdAt", m.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                })
            }
            root.put(chatId, arr)
        }
        prefs.edit().putString("messages", root.toString()).apply()
    }

    private fun loadStatuses(): List<StatusUpdate> {
        val raw = prefs.getString("statuses", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val ts = Timestamp(Date(o.optLong("createdAt", System.currentTimeMillis())))
                StatusUpdate(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    authorName = o.optString("authorName"),
                    mediaType = o.optString("mediaType", "text"),
                    mediaBase64 = o.optString("mediaBase64").takeIf { it.isNotBlank() },
                    videoUri = o.optString("videoUri").takeIf { it.isNotBlank() },
                    text = o.optString("text"),
                    backgroundColorHex = o.optString("backgroundColorHex", "#075E54"),
                    viewerUids = jsonArrayToList(o.optJSONArray("viewerUids")),
                    seenBy = jsonArrayToList(o.optJSONArray("seenBy")),
                    createdAt = ts,
                    updatedAt = ts
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistStatuses() {
        val arr = JSONArray()
        statusesFlow.value.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("userId", s.userId)
                put("authorName", s.authorName)
                put("mediaType", s.mediaType)
                put("mediaBase64", s.mediaBase64.orEmpty())
                put("videoUri", s.videoUri.orEmpty())
                put("text", s.text)
                put("backgroundColorHex", s.backgroundColorHex)
                put("viewerUids", JSONArray(s.viewerUids))
                put("seenBy", JSONArray(s.seenBy))
                put("createdAt", s.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString("statuses", arr.toString()).apply()
    }

    private fun loadCalls(): List<CallRecord> {
        val raw = prefs.getString("calls", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val ts = Timestamp(Date(o.optLong("createdAt", System.currentTimeMillis())))
                CallRecord(
                    id = o.optString("id"),
                    callerId = o.optString("callerId"),
                    callerName = o.optString("callerName"),
                    receiverId = o.optString("receiverId"),
                    receiverName = o.optString("receiverName"),
                    memberUids = jsonArrayToList(o.optJSONArray("memberUids")),
                    callType = o.optString("callType", "voice"),
                    status = o.optString("status", "ended"),
                    durationSeconds = o.optLong("durationSeconds", 0L),
                    createdAt = ts,
                    updatedAt = ts
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCalls() {
        val arr = JSONArray()
        callsFlow.value.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("callerId", c.callerId)
                put("callerName", c.callerName)
                put("receiverId", c.receiverId)
                put("receiverName", c.receiverName)
                put("memberUids", JSONArray(c.memberUids))
                put("callType", c.callType)
                put("status", c.status)
                put("durationSeconds", c.durationSeconds)
                put("createdAt", c.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString("calls", arr.toString()).apply()
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i -> arr.optString(i) }
    }

    private companion object {
        val HANDLE_REGEX = Regex("^[a-z0-9_]{3,30}$")
    }
}
