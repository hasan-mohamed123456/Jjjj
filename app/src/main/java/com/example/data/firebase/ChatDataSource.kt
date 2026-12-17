package com.example.data.firebase

import com.example.data.model.CallRecord
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Contact
import com.example.data.model.StatusUpdate
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

data class MessageContentDraft(
    val messageType: String = "text",
    val text: String = "",
    val imageBase64: String? = null,
    val audioBase64: String? = null,
    val audioDurationSec: Long = 0L,
    val fileName: String? = null,
    val fileSizeBytes: Long = 0L,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val locationLabel: String? = null,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val sharedContactName: String? = null,
    val sharedContactHandle: String? = null,
    val forwardedFromName: String? = null
)

interface ChatDataSource {
    val isCloudBacked: Boolean

    fun observeUserProfile(userId: String): Flow<UserProfile?>
    fun observeContacts(userId: String): Flow<List<Contact>>
    fun observeChats(userId: String): Flow<List<ChatThread>>
    fun observeChat(userId: String, chatId: String): Flow<ChatThread?>
    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>>
    fun observeStatuses(userId: String): Flow<List<StatusUpdate>>
    fun observeCalls(userId: String): Flow<List<CallRecord>>

    suspend fun ensureUserInitialized(): Result<UserProfile>
    suspend fun updatePresence(online: Boolean): Result<Unit>
    suspend fun updateProfile(
        currentProfile: UserProfile,
        displayName: String,
        about: String,
        requestedHandle: String,
        photoBase64: String? = currentProfile.photoBase64
    ): Result<Unit>

    suspend fun addContactByHandle(rawHandle: String): Result<Contact>
    suspend fun toggleBlockContact(contactId: String, blocked: Boolean): Result<Unit>
    suspend fun deleteContact(contactId: String): Result<Unit>

    suspend fun getOrCreateSelfChat(userProfile: UserProfile): Result<String>
    suspend fun getOrCreateDirectChat(userProfile: UserProfile, contact: Contact): Result<String>
    suspend fun createSecretChat(
        userProfile: UserProfile,
        contact: Contact,
        disappearingSeconds: Long = 60L
    ): Result<String>
    suspend fun createGroupChat(
        userProfile: UserProfile,
        title: String,
        selectedContacts: List<Contact>,
        description: String = ""
    ): Result<String>
    suspend fun createChannelChat(
        userProfile: UserProfile,
        title: String,
        description: String,
        subscribers: List<Contact>
    ): Result<String>

    suspend fun addMembersToChat(chat: ChatThread, newContacts: List<Contact>): Result<Unit>
    suspend fun updateChatMetadata(
        chat: ChatThread,
        title: String = chat.title,
        description: String = chat.description,
        disappearingSeconds: Long = chat.disappearingSeconds
    ): Result<Unit>
    suspend fun setChatDisappearingTimer(chat: ChatThread, seconds: Long): Result<Unit>
    suspend fun pinChatMessage(chat: ChatThread, message: ChatMessage?): Result<Unit>
    suspend fun clearChatMessages(chat: ChatThread): Result<Unit>

    suspend fun toggleChatFlag(chat: ChatThread, field: String, enabled: Boolean): Result<Unit>
    suspend fun markChatRead(
        chat: ChatThread,
        messages: List<ChatMessage>,
        updateReadReceipts: Boolean = true
    ): Result<Unit>

    suspend fun sendMessage(
        chat: ChatThread,
        senderName: String,
        text: String,
        imageBase64: String? = null,
        replyTo: ChatMessage? = null,
        customMessageId: String? = null
    ): Result<Unit>

    suspend fun sendRichMessage(
        chat: ChatThread,
        senderName: String,
        draft: MessageContentDraft,
        replyTo: ChatMessage? = null,
        customMessageId: String? = null
    ): Result<Unit>

    suspend fun editMessage(chatId: String, message: ChatMessage, newText: String): Result<Unit>
    suspend fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit>
    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit>
    suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit>
    suspend fun deleteMessageForEveryone(chatId: String, message: ChatMessage): Result<Unit>

    suspend fun postStatus(
        userProfile: UserProfile,
        text: String,
        backgroundColorHex: String,
        contacts: List<Contact>
    ): Result<Unit>

    suspend fun postRichStatus(
        userProfile: UserProfile,
        text: String,
        backgroundColorHex: String,
        contacts: List<Contact>,
        mediaType: String = "text",
        mediaBase64: String? = null,
        videoUri: String? = null
    ): Result<Unit>

    suspend fun markStatusSeen(status: StatusUpdate): Result<Unit>
    suspend fun deleteStatus(statusId: String): Result<Unit>

    suspend fun startCall(
        callerProfile: UserProfile,
        receiverUid: String,
        receiverName: String,
        callType: String
    ): Result<CallRecord>

    suspend fun endCall(callId: String, durationSeconds: Long): Result<Unit>
    suspend fun deleteCall(callId: String): Result<Unit>
}
