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
    CLASSIC("أزرق ليلي وأبيض ناصع", 0xFFFFFFFFL, 0xFF060D1EL),
    AZURE_GLASS("زجاجي أزرق سطحي", 0xFFEFF6FFL, 0xFF0A1936L),
    EMERALD_MINT("نعناع زمردي", 0xFFE6F4EAL, 0xFF091B16L),
    WARM_SAND("رملي دافئ", 0xFFF7EFE5L, 0xFF1A1612L),
    MIDNIGHT_SLATE("داكن أنيق", 0xFFECEFF4L, 0xFF111827L)
}

enum class SmartDndMode(val labelAr: String, val shortHintAr: String) {
    OFF("متاح (الكل)", "استقبال جميع التنبيهات كالمعتاد"),
    FOCUS_URGENT_ONLY("عدم المقاطعة الذكي", "يسمح فقط بالرسائل العاجلة أو ذات المفتاح"),
    DEEP_SILENCE("وضع الصمت العميق", "تركيز كامل بدون أي مقاطعة")
}

enum class MoodAura(
    val labelAr: String,
    val emoji: String,
    val hintAr: String,
    val accentHex: Long
) {
    CLASSIC("مدار هادئ", "✨", "التوازن الكلاسيكي اليومي", 0xFF1D4ED8L),
    FOCUS("تركيز عميق", "🌊", "منغمس في الإنجاز والإبداع", 0xFF0284C7L),
    INSPIRED("إلهام وطاقة", "⚡", "أفكار متجددة وحماس", 0xFF38BDF8L),
    NIGHT_OWL("سكون ليلي", "🌙", "أجواء ليلية دافئة", 0xFF6366F1L),
    CELEBRATE("لحظة فرح", "🎉", "مشاركة البهجة مع الأصدقاء", 0xFFF59E0BL)
}

@Keep
data class TimeCapsuleEntry(
    val id: String = "",
    val title: String = "",
    val secretText: String = "",
    val createdAtMillis: Long = 0L,
    val unlockAtMillis: Long = 0L,
    val sealedLabel: String = ""
) {
    fun isUnlocked(nowMillis: Long = System.currentTimeMillis()): Boolean = nowMillis >= unlockAtMillis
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
    val about: String = "مرحباً! أستخدم مدار",
    val photoUrl: String? = null,
    val photoBase64: String? = null,
    val online: Boolean = true,
    @ServerTimestamp val lastSeen: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    // Extended profile identity (persisted locally / overlaid on UserProfile)
    @get:Exclude val coverColorHex: String = "#0B2559",
    @get:Exclude val workTitle: String = "",
    @get:Exclude val educationTitle: String = "",
    @get:Exclude val bioLinks: List<String> = emptyList(),
    @get:Exclude val profileSong: String = "",
    @get:Exclude val hobbies: List<String> = emptyList(),
    @get:Exclude val isPrivateAccount: Boolean = false,
    @get:Exclude val isProfessionalAccount: Boolean = false,
    @get:Exclude val isBusinessMode: Boolean = false,
    @get:Exclude val isPremiumMember: Boolean = false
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
    @ServerTimestamp val updatedAt: Timestamp? = null,
    // Extended group / channel / privacy capabilities
    @get:Exclude val chatTopics: List<String> = emptyList(),
    @get:Exclude val pinnedTopics: List<String> = emptyList(),
    @get:Exclude val hideMemberList: Boolean = false,
    @get:Exclude val joinRequests: List<String> = emptyList(),
    @get:Exclude val adminsUids: List<String> = emptyList(),
    @get:Exclude val welcomeMessage: String = "",
    @get:Exclude val linkedCommunityId: String? = null,
    @get:Exclude val memberCanPost: Boolean = true,
    @get:Exclude val memberCanInvite: Boolean = true,
    @get:Exclude val lockedByUids: List<String> = emptyList()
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
    // Phase 1 Smart Conversations fields
    val moodCondition: String? = null,
    val releaseAtMillis: Long? = null,
    val unlockedBy: List<String> = emptyList(),
    val vaultHiddenBy: List<String> = emptyList(),
    val endingOptions: List<String> = emptyList(),
    val endingOutcomes: List<String> = emptyList(),
    val chosenEndingIndex: Long? = null,
    val chosenEndingBy: String? = null,
    val parentThreadId: String? = null,
    val sequenceSteps: List<String> = emptyList(),
    val sequenceUnlockedCount: Long = 1L,
    val lockHint: String? = null,
    val lockKeySalt: String? = null,
    val lockKeyHash: String? = null,
    val isUrgentKey: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val isPendingWrite: Boolean = false,
    // Extended Telegram & WhatsApp messaging fields
    @get:Exclude val topicTag: String? = null,
    @get:Exclude val isSilent: Boolean = false,
    @get:Exclude val scheduledAtMillis: Long? = null,
    @get:Exclude val messageEffect: String? = null,
    @get:Exclude val isViewOnce: Boolean = false,
    @get:Exclude val viewedBy: List<String> = emptyList(),
    @get:Exclude val isLiveLocation: Boolean = false,
    @get:Exclude val hashtags: List<String> = emptyList(),
    @get:Exclude val voiceTranscript: String? = null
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
    val backgroundColorHex: String = "#1D4ED8",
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

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String? = null,
    val authorPhotoBase64: String? = null,
    val sectionType: String = "community", // "community" | "media" | "reel"
    val caption: String = "",
    val mediaImagesBase64: List<String> = emptyList(),
    val videoUri: String? = null,
    val reelAudioTitle: String? = null,
    val groupId: String? = null,
    val groupName: String? = null,
    val categoryTag: String = "عام",
    val sharedFromTitle: String? = null,
    val likedBy: List<String> = emptyList(),
    val reactionCounts: Map<String, Long> = emptyMap(),
    val savedBy: List<String> = emptyList(),
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    // Extended Facebook & Instagram post fields
    @get:Exclude val feelingMood: String? = null,
    @get:Exclude val backgroundHex: String? = null,
    @get:Exclude val taggedFriends: List<String> = emptyList(),
    @get:Exclude val pollQuestion: String? = null,
    @get:Exclude val pollOptions: List<String> = emptyList(),
    @get:Exclude val pollVotes: Map<String, Long> = emptyMap(),
    @get:Exclude val collabHandle: String? = null,
    @get:Exclude val isPinnedToProfile: Boolean = false,
    @get:Exclude val isArchived: Boolean = false,
    @get:Exclude val isDraft: Boolean = false,
    @get:Exclude val scheduledAtMillis: Long? = null,
    @get:Exclude val originalAuthorTag: String? = null,
    @get:Exclude val edited: Boolean = false,
    @get:Exclude val viewsCount: Long = 0L,
    @get:Exclude val locationLabel: String? = null,
    @get:Exclude val externalLink: String? = null
)

@Keep
@IgnoreExtraProperties
data class SocialComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoBase64: String? = null,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialStory(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoBase64: String? = null,
    val mediaType: String = "text", // "text" | "image" | "video"
    val imageBase64: String? = null,
    val videoUri: String? = null,
    val text: String = "",
    val backgroundHex: String = "#0B2559",
    val seenBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    // Extended Story interactive stickers & audience
    @get:Exclude val musicTitle: String? = null,
    @get:Exclude val stickerEmoji: String? = null,
    @get:Exclude val locationTag: String? = null,
    @get:Exclude val linkUrl: String? = null,
    @get:Exclude val audienceType: String = "all", // "all" | "close_friends" | "custom_hide"
    @get:Exclude val hiddenFromUids: List<String> = emptyList(),
    @get:Exclude val pollQuestion: String? = null,
    @get:Exclude val pollOptions: List<String> = emptyList(),
    @get:Exclude val pollVotes: Map<String, Long> = emptyMap(),
    @get:Exclude val quizQuestion: String? = null,
    @get:Exclude val quizOptions: List<String> = emptyList(),
    @get:Exclude val quizCorrectIdx: Int = 0,
    @get:Exclude val qaPrompt: String? = null,
    @get:Exclude val qaAnswers: List<String> = emptyList(),
    @get:Exclude val countdownTitle: String? = null,
    @get:Exclude val countdownMillis: Long? = null,
    @get:Exclude val isDualCamera: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SocialGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "عام",
    val coverHex: String = "#1D4ED8",
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val isPrivate: Boolean = false,
    @get:Exclude val groupFiles: List<String> = emptyList(),
    @get:Exclude val rulesText: String = ""
)

@Keep
@IgnoreExtraProperties
data class SocialFollow(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val targetUid: String = "",
    val followerName: String = "",
    val targetName: String = "",
    val targetHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- EXTENDED PLATFORM DOMAIN MODELS (4-Platform Unified Features) ---

@Keep
data class PrivacySettings(
    val hidePhoneNumber: Boolean = false,
    val lastSeenAudience: String = "الكل", // "الكل" | "جهات الاتصال" | "لا أحد"
    val profilePhotoAudience: String = "الكل",
    val callsAudience: String = "الكل",
    val groupsInviteAudience: String = "الكل",
    val hideActivityStatus: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val twoFactorHint: String = "",
    val passkeysEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val muteUnknownCallers: Boolean = false,
    val protectIpInCalls: Boolean = false,
    val scamAlertsEnabled: Boolean = true,
    val sensitiveContentFilter: Boolean = true,
    val autoDeleteAccountMonths: Int = 12, // 1, 3, 6, 12
    val commentControlMode: String = "الكل", // "الكل" | "المتابعون" | "لا أحد"
    val messageRequestControl: String = "طلبات المراسلة",
    val reviewTagsBeforeShow: Boolean = false,
    val profileVisibility: String = "عام" // "عام" | "الأصدقاء فقط" | "خاص"
)

@Keep
data class ConnectedSession(
    val id: String = "",
    val deviceName: String = "",
    val platform: String = "",
    val locationLabel: String = "",
    val lastActiveMillis: Long = 0L,
    val isCurrent: Boolean = false
)

@Keep
data class ScheduledEvent(
    val id: String = "",
    val scopeId: String = "", // chatId or pageId
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val eventAtMillis: Long = 0L,
    val rsvpGoingUids: List<String> = emptyList(),
    val eventType: String = "group_event" // "group_event" | "voice_chat" | "call_link"
)

@Keep
data class SocialPage(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val adminRoles: Map<String, String> = emptyMap(),
    val followerCount: Int = 1,
    val ratingAvg: Float = 4.8f,
    val reviews: List<String> = emptyList(),
    val scheduledPosts: List<String> = emptyList(),
    val createdBy: String = ""
)

@Keep
data class MarketplaceItem(
    val id: String = "",
    val title: String = "",
    val priceLabel: String = "",
    val category: String = "إلكترونيات",
    val location: String = "بغداد",
    val description: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val sellerHandle: String = "",
    val imageBase64: String? = null,
    val itemType: String = "product" // "product" | "job" | "news"
)

@Keep
data class FriendNote(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    val musicTitle: String? = null,
    val createdAtMillis: Long = 0L
)

@Keep
data class SavedCollection(
    val id: String = "",
    val name: String = "",
    val postIds: List<String> = emptyList()
)

@Keep
data class FriendRequest(
    val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromHandle: String = "",
    val mutualCount: Int = 0,
    val status: String = "pending" // "pending" | "accepted"
)

@Keep
data class StoryHighlight(
    val id: String = "",
    val title: String = "",
    val coverEmoji: String = "✨",
    val storyIds: List<String> = emptyList()
)

@Keep
data class DeletedPostBackup(
    val id: String = "",
    val sectionType: String = "community",
    val caption: String = "",
    val categoryTag: String = "عام",
    val deletedAtMillis: Long = 0L
)

@Keep
data class ChatFolderConfig(
    val id: String = "",
    val title: String = "",
    val filterType: String = "all" // "all" | "unread" | "groups" | "channels" | "secret" | "locked"
)

@Keep
data class ChatManagementMeta(
    val chatId: String = "",
    val topics: List<String> = emptyList(),
    val pinnedTopics: List<String> = emptyList(),
    val hideMemberList: Boolean = false,
    val joinRequests: List<String> = emptyList(),
    val adminsUids: List<String> = emptyList(),
    val welcomeMessage: String = "",
    val linkedCommunityId: String? = null,
    val memberCanPost: Boolean = true,
    val memberCanInvite: Boolean = true
)

@Keep
data class MessageExtendedMeta(
    val messageId: String = "",
    val topicTag: String? = null,
    val isSilent: Boolean = false,
    val scheduledAtMillis: Long? = null,
    val messageEffect: String? = null,
    val isViewOnce: Boolean = false,
    val viewedBy: List<String> = emptyList(),
    val isLiveLocation: Boolean = false,
    val voiceTranscript: String? = null
)

@Keep
data class PostExtendedMeta(
    val postId: String = "",
    val feelingMood: String? = null,
    val backgroundHex: String? = null,
    val taggedFriends: List<String> = emptyList(),
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Long> = emptyMap(),
    val collabHandle: String? = null,
    val isPinnedToProfile: Boolean = false,
    val isArchived: Boolean = false,
    val isDraft: Boolean = false,
    val scheduledAtMillis: Long? = null,
    val edited: Boolean = false,
    val viewsCount: Long = 0L,
    val locationLabel: String? = null,
    val externalLink: String? = null
)

@Keep
data class StoryExtendedMeta(
    val storyId: String = "",
    val musicTitle: String? = null,
    val stickerEmoji: String? = null,
    val locationTag: String? = null,
    val linkUrl: String? = null,
    val audienceType: String = "all",
    val hiddenFromUids: List<String> = emptyList(),
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Long> = emptyMap(),
    val quizQuestion: String? = null,
    val quizOptions: List<String> = emptyList(),
    val quizCorrectIdx: Int = 0,
    val qaPrompt: String? = null,
    val qaAnswers: List<String> = emptyList(),
    val countdownTitle: String? = null,
    val countdownMillis: Long? = null,
    val isDualCamera: Boolean = false
)

@Keep
data class UserProfileExtras(
    val uid: String = "",
    val coverColorHex: String = "#0B2559",
    val workTitle: String = "",
    val educationTitle: String = "",
    val bioLinks: List<String> = emptyList(),
    val profileSong: String = "",
    val hobbies: List<String> = emptyList(),
    val isPrivateAccount: Boolean = false,
    val isProfessionalAccount: Boolean = false,
    val isBusinessMode: Boolean = false,
    val isPremiumMember: Boolean = false
)

@Keep
data class BotProfile(
    val handle: String,
    val name: String,
    val description: String,
    val emoji: String,
    val sampleCommands: List<String>
)

@Keep
data class StorageBreakdown(
    val totalKb: Long,
    val mediaKb: Long,
    val audioKb: Long,
    val filesKb: Long,
    val stickersKb: Long,
    val largeItemsCount: Int
)
