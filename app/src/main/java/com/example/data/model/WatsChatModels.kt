package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي حسب النظام"),
    LIGHT("الوضع الفاتح"),
    DARK("الوضع الداكن")
}

enum class ChatWallpaperPreset(val labelAr: String, val lightColorHex: Long, val darkColorHex: Long) {
    CLASSIC("واتساب الكلاسيكي", 0xFFEFEAE2L, 0xFF0B141AL),
    TELEGRAM_BLUE("تيليجرام الأزرق", 0xFFE3F2FDL, 0xFF0E1621L),
    EMERALD_MINT("نعناع زمردي", 0xFFE6F4EAL, 0xFF091B16L),
    WARM_SAND("رملي دافئ", 0xFFF7EFE5L, 0xFF1A1612L),
    MIDNIGHT_SLATE("داكن أنيق", 0xFFECEFF4L, 0xFF111827L)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phoneNumber: String? = null,
    val handle: String = "",
    val about: String = "مرحباً! أستخدم واتس غرام",
    val photoUrl: String? = null,
    val photoBase64: String? = null,
    val online: Boolean = true,
    @ServerTimestamp val lastSeen: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicHandle(
    @DocumentId val id: String = "",
    val uid: String = "",
    val handle: String = "",
    val displayName: String = "",
    val about: String = "",
    val photoUrl: String? = null,
    val photoBase64: String? = null,
    val online: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Contact(
    @DocumentId val id: String = "",
    val contactUid: String = "",
    val handle: String = "",
    val displayName: String = "",
    val about: String = "",
    val photoUrl: String? = null,
    val photoBase64: String? = null,
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val chatType: String = "direct",
    val title: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberPhotos: Map<String, String> = emptyMap(),
    val createdBy: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageType: String = "text",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val unreadCounts: Map<String, Long> = emptyMap(),
    val pinnedBy: List<String> = emptyList(),
    val mutedBy: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val disappearingSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolveTitle(currentUid: String): String {
        return when (chatType) {
            "self" -> if (title.isNotBlank()) title else "الرسائل المحفوظة (ملاحظاتي)"
            "group" -> if (title.isNotBlank()) title else "مجموعة"
            "channel" -> if (title.isNotBlank()) title else "قناة"
            "secret" -> {
                val otherUid = memberUids.firstOrNull { it != currentUid } ?: currentUid
                val peer = memberNames[otherUid]?.takeIf { it.isNotBlank() } ?: title.ifBlank { "مستخدم" }
                "🔒 $peer"
            }
            else -> {
                val otherUid = memberUids.firstOrNull { it != currentUid } ?: currentUid
                memberNames[otherUid]?.takeIf { it.isNotBlank() } ?: title.ifBlank { "مستخدم" }
            }
        }
    }

    fun resolvePhotoUrl(currentUid: String): String? {
        if (chatType == "group" || chatType == "channel") return null
        val otherUid = if (chatType == "self") currentUid else memberUids.firstOrNull { it != currentUid } ?: currentUid
        return memberPhotos[otherUid]?.takeIf { it.isNotBlank() }
    }

    fun unreadCountFor(uid: String): Int {
        val raw = unreadCounts[uid]
        return (raw as? Number)?.toInt() ?: 0
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val messageType: String = "text",
    val text: String = "",
    val imageBase64: String? = null,
    val audioBase64: String? = null,
    val audioDurationSec: Long = 0L,
    val fileName: String? = null,
    val fileSizeBytes: Long = 0L,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Long> = emptyMap(),
    val locationLabel: String? = null,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val sharedContactName: String? = null,
    val sharedContactHandle: String? = null,
    val forwardedFromName: String? = null,
    val edited: Boolean = false,
    val expiresAtMillis: Long? = null,
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToText: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val readBy: List<String> = emptyList(),
    val starredBy: List<String> = emptyList(),
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val isPendingWrite: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val mediaType: String = "text",
    val mediaBase64: String? = null,
    val videoUri: String? = null,
    val text: String = "",
    val backgroundColorHex: String = "#008069",
    val viewerUids: List<String> = emptyList(),
    val seenBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val memberUids: List<String> = emptyList(),
    val callType: String = "voice",
    val status: String = "ringing",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CustomSticker(
    val id: String,
    val base64: String,
    val label: String = ""
)
