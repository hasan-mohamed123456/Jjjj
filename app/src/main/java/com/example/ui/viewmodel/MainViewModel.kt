package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ChatDataSource
import com.example.data.firebase.MessageContentDraft
import com.example.data.model.CallRecord
import com.example.data.model.ChatFolderConfig
import com.example.data.model.ChatManagementMeta
import com.example.data.model.ChatThread
import com.example.data.model.ChatWallpaperPreset
import com.example.data.model.ConnectedSession
import com.example.data.model.Contact
import com.example.data.model.CustomSticker
import com.example.data.model.DeletedPostBackup
import com.example.data.model.FriendNote
import com.example.data.model.FriendRequest
import com.example.data.model.MadarUtilities
import com.example.data.model.MarketplaceItem
import com.example.data.model.MoodAura
import com.example.data.model.PostExtendedMeta
import com.example.data.model.PrivacySettings
import com.example.data.model.SavedCollection
import com.example.data.model.ScheduledEvent
import com.example.data.model.SmartDndMode
import com.example.data.model.SocialComment
import com.example.data.model.SocialFollow
import com.example.data.model.SocialGroup
import com.example.data.model.SocialPage
import com.example.data.model.SocialPost
import com.example.data.model.SocialStory
import com.example.data.model.StatusUpdate
import com.example.data.model.StoryExtendedMeta
import com.example.data.model.StoryHighlight
import com.example.data.model.ThemeMode
import com.example.data.model.TimeCapsuleEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileExtras
import com.example.data.preferences.ThemePreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChatFilter(val labelAr: String) {
    ALL("الكل"),
    UNREAD("غير مقروءة"),
    PERSONAL("شخصية"),
    GROUPS("المجموعات"),
    CHANNELS("القنوات"),
    ARCHIVED("المؤرشفة")
}

class MainViewModel(
    private val repository: ChatDataSource,
    private val themePreferences: ThemePreferences,
    val currentUserId: String
) : ViewModel() {

    val isCloudBacked: Boolean
        get() = repository.isCloudBacked

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _activeCall = MutableStateFlow<CallRecord?>(null)
    val activeCall: StateFlow<CallRecord?> = _activeCall.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeMode.SYSTEM)

    val chatWallpaper: StateFlow<ChatWallpaperPreset> = themePreferences.chatWallpaper
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ChatWallpaperPreset.CLASSIC)

    val readReceiptsEnabled: StateFlow<Boolean> = themePreferences.readReceiptsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val enterToSend: StateFlow<Boolean> = themePreferences.enterToSend
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val lastSeenVisible: StateFlow<Boolean> = themePreferences.lastSeenVisible
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val hidePreviewWhenLocked: StateFlow<Boolean> = themePreferences.hidePreviewWhenLocked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val appLockPin: StateFlow<String?> = themePreferences.appLockPin
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val customStickers: StateFlow<List<CustomSticker>> = themePreferences.customStickers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val webSocketUrl: StateFlow<String> = themePreferences.webSocketUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), "")

    val webSocketEnabled: StateFlow<Boolean> = themePreferences.webSocketEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val smartDndMode: StateFlow<SmartDndMode> = themePreferences.smartDndMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SmartDndMode.OFF)

    val smartDndAutoReply: StateFlow<String> = themePreferences.smartDndAutoReply
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            "في وضع التركيز الذكي حالياً؛ سأرد عليك فور تفرغي ✨"
        )

    val vaultPasscode: StateFlow<String?> = themePreferences.vaultPasscode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val moodAura: StateFlow<MoodAura> = themePreferences.moodAura
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), MoodAura.CLASSIC)

    val moodNote: StateFlow<String> = themePreferences.moodNote
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), "")

    val timeCapsules: StateFlow<List<TimeCapsuleEntry>> = themePreferences.timeCapsules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val chatDrafts: StateFlow<Map<String, String>> = themePreferences.chatDrafts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val chatFolders: StateFlow<List<ChatFolderConfig>> = themePreferences.chatFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val lockedChatIds: StateFlow<List<String>> = themePreferences.lockedChatIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val lockedChatsSecretCode: StateFlow<String?> = themePreferences.lockedChatsSecretCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val privacySettings: StateFlow<PrivacySettings> = themePreferences.privacySettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PrivacySettings())

    val connectedSessions: StateFlow<List<ConnectedSession>> = themePreferences.connectedSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val scheduledEvents: StateFlow<List<ScheduledEvent>> = themePreferences.scheduledEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val socialPages: StateFlow<List<SocialPage>> = themePreferences.socialPages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val marketplaceItems: StateFlow<List<MarketplaceItem>> = themePreferences.marketplaceItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val friendNotes: StateFlow<List<FriendNote>> = themePreferences.friendNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val savedCollections: StateFlow<List<SavedCollection>> = themePreferences.savedCollections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val storyHighlights: StateFlow<List<StoryHighlight>> = themePreferences.storyHighlights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val recentlyDeletedPosts: StateFlow<List<DeletedPostBackup>> = themePreferences.recentlyDeletedPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val friendRequests: StateFlow<List<FriendRequest>> = themePreferences.friendRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val closeFriendsUids: StateFlow<List<String>> = themePreferences.closeFriendsUids
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val restrictedUids: StateFlow<List<String>> = themePreferences.restrictedUids
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val mutedUids: StateFlow<List<String>> = themePreferences.mutedUids
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val offensiveKeywords: StateFlow<List<String>> = themePreferences.offensiveKeywords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val userProfileExtras: StateFlow<UserProfileExtras> = themePreferences.userProfileExtras
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UserProfileExtras(uid = currentUserId))

    val postExtendedMap: StateFlow<Map<String, PostExtendedMeta>> = themePreferences.postExtendedMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val storyExtendedMap: StateFlow<Map<String, StoryExtendedMeta>> = themePreferences.storyExtendedMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val registeredAccounts: StateFlow<List<UserProfile>> = themePreferences.registeredAccountProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiState("تعذر تحميل الملف الشخصي")

    val contacts: StateFlow<UiState<List<Contact>>> = repository.observeContacts(currentUserId)
        .toUiState("تعذر تحميل جهات الاتصال")

    val chats: StateFlow<UiState<List<ChatThread>>> = repository.observeChats(currentUserId)
        .toUiState("تعذر تحميل الدردشات")

    val statuses: StateFlow<UiState<List<StatusUpdate>>> = repository.observeStatuses(currentUserId)
        .toUiState("تعذر تحميل الحالات")

    val calls: StateFlow<UiState<List<CallRecord>>> = repository.observeCalls(currentUserId)
        .toUiState("تعذر تحميل سجل المكالمات")

    val socialPosts: StateFlow<UiState<List<SocialPost>>> = combine(
        repository.observeSocialPosts(),
        themePreferences.postExtendedMap
    ) { posts, extMap ->
        posts.map { post ->
            val ext = extMap[post.id] ?: return@map post
            post.copy(
                feelingMood = ext.feelingMood ?: post.feelingMood,
                backgroundHex = ext.backgroundHex ?: post.backgroundHex,
                taggedFriends = ext.taggedFriends.ifEmpty { post.taggedFriends },
                pollQuestion = ext.pollQuestion ?: post.pollQuestion,
                pollOptions = ext.pollOptions.ifEmpty { post.pollOptions },
                pollVotes = ext.pollVotes.ifEmpty { post.pollVotes },
                collabHandle = ext.collabHandle ?: post.collabHandle,
                isPinnedToProfile = ext.isPinnedToProfile || post.isPinnedToProfile,
                isArchived = ext.isArchived || post.isArchived,
                isDraft = ext.isDraft || post.isDraft,
                scheduledAtMillis = ext.scheduledAtMillis ?: post.scheduledAtMillis,
                edited = ext.edited || post.edited,
                viewsCount = maxOf(post.viewsCount, ext.viewsCount),
                locationLabel = ext.locationLabel ?: post.locationLabel,
                externalLink = ext.externalLink ?: post.externalLink
            )
        }
    }.toUiState("تعذر تحميل المنشورات")

    val socialStories: StateFlow<UiState<List<SocialStory>>> = combine(
        repository.observeSocialStories(),
        themePreferences.storyExtendedMap
    ) { stories, extMap ->
        stories.map { story ->
            val ext = extMap[story.id] ?: return@map story
            story.copy(
                musicTitle = ext.musicTitle ?: story.musicTitle,
                stickerEmoji = ext.stickerEmoji ?: story.stickerEmoji,
                locationTag = ext.locationTag ?: story.locationTag,
                linkUrl = ext.linkUrl ?: story.linkUrl,
                audienceType = ext.audienceType,
                hiddenFromUids = ext.hiddenFromUids,
                pollQuestion = ext.pollQuestion ?: story.pollQuestion,
                pollOptions = ext.pollOptions.ifEmpty { story.pollOptions },
                pollVotes = ext.pollVotes.ifEmpty { story.pollVotes },
                quizQuestion = ext.quizQuestion ?: story.quizQuestion,
                quizOptions = ext.quizOptions.ifEmpty { story.quizOptions },
                quizCorrectIdx = ext.quizCorrectIdx,
                qaPrompt = ext.qaPrompt ?: story.qaPrompt,
                qaAnswers = ext.qaAnswers.ifEmpty { story.qaAnswers },
                countdownTitle = ext.countdownTitle ?: story.countdownTitle,
                countdownMillis = ext.countdownMillis ?: story.countdownMillis,
                isDualCamera = ext.isDualCamera || story.isDualCamera
            )
        }
    }.toUiState("تعذر تحميل القصص")

    val socialGroups: StateFlow<UiState<List<SocialGroup>>> = repository.observeSocialGroups()
        .toUiState("تعذر تحميل المجموعات")

    val socialFollows: StateFlow<UiState<List<SocialFollow>>> = repository.observeSocialFollows()
        .toUiState("تعذر تحميل المتابعين")

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized()
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "تعذر تهيئة الحساب")
                }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error: $fallbackMsg", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { themePreferences.setThemeMode(mode) }
    }

    fun setChatWallpaper(preset: ChatWallpaperPreset) {
        viewModelScope.launch {
            themePreferences.setChatWallpaper(preset)
            _events.tryEmit("تم تغيير خلفية الدردشة إلى ${preset.labelAr}")
        }
    }

    fun setReadReceipts(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setReadReceiptsEnabled(enabled) }
    }

    fun setEnterToSend(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setEnterToSend(enabled) }
    }

    fun setLastSeenVisible(visible: Boolean) {
        viewModelScope.launch { themePreferences.setLastSeenVisible(visible) }
    }

    fun setHidePreviewWhenLocked(hide: Boolean) {
        viewModelScope.launch { themePreferences.setHidePreviewWhenLocked(hide) }
    }

    fun setAppLockPin(pin: String?) {
        viewModelScope.launch {
            themePreferences.setAppLockPin(pin)
            _events.tryEmit(if (pin.isNullOrBlank()) "تم إلغاء قفل التطبيق" else "تم تفعيل رمز قفل التطبيق (PIN)")
        }
    }

    fun addCustomSticker(base64: String, label: String, onSaved: (CustomSticker) -> Unit = {}) {
        viewModelScope.launch {
            val saved = themePreferences.addCustomSticker(base64, label)
            _events.tryEmit("تم حفظ الملصق في حزمتك")
            onSaved(saved)
        }
    }

    fun deleteCustomSticker(stickerId: String) {
        viewModelScope.launch {
            themePreferences.deleteCustomSticker(stickerId)
            _events.tryEmit("تم حذف الملصق")
        }
    }

    fun setWebSocketConfig(url: String, enabled: Boolean) {
        viewModelScope.launch { themePreferences.setWebSocketConfig(url, enabled) }
    }

    fun setSmartDndConfig(mode: SmartDndMode, autoReply: String) {
        viewModelScope.launch {
            themePreferences.setSmartDndConfig(mode, autoReply)
            _events.tryEmit("تم تحديث وضع عدم المقاطعة: ${mode.labelAr}")
        }
    }

    fun setVaultPasscode(pin: String?) {
        viewModelScope.launch {
            themePreferences.setVaultPasscode(pin)
            _events.tryEmit(if (pin.isNullOrBlank()) "تم إلغاء قفل صندوق المخفية" else "تم تعيين رمز صندوق الرسائل المخفية")
        }
    }

    fun setMoodAura(aura: MoodAura, note: String) {
        viewModelScope.launch {
            themePreferences.setMoodAuraConfig(aura, note)
            _events.tryEmit("تم تحديث هالة المزاج: ${aura.emoji} ${aura.labelAr}")
        }
    }

    fun createTimeCapsule(title: String, secretText: String, durationMillis: Long, sealedLabel: String) {
        viewModelScope.launch {
            themePreferences.addTimeCapsule(title, secretText, durationMillis, sealedLabel)
            _events.tryEmit("تم إغلاق كبسولة المستقبل بنجاح ⏳")
        }
    }

    fun deleteTimeCapsule(capsuleId: String) {
        viewModelScope.launch {
            themePreferences.deleteTimeCapsule(capsuleId)
            _events.tryEmit("تمت إزالة الكبسولة")
        }
    }

    suspend fun prepareSignOutCleanup() {
        repository.updatePresence(online = false)
    }

    fun updateProfile(
        currentProfile: UserProfile,
        displayName: String,
        about: String,
        handle: String,
        photoBase64: String? = currentProfile.photoBase64,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.updateProfile(currentProfile, displayName, about, handle, photoBase64)
                .onSuccess {
                    _events.tryEmit("تم تحديث الملف الشخصي")
                    onSuccess()
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "تعذر تحديث الملف الشخصي")
                }
            _isActionBusy.value = false
        }
    }

    fun retryInitialization() {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.ensureUserInitialized()
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "تعذر تهيئة الحساب")
                }
            _isActionBusy.value = false
        }
    }

    fun toggleBlockContact(contact: Contact) {
        val targetBlocked = !contact.blocked
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.toggleBlockContact(contact.id, targetBlocked)
                .onSuccess {
                    _events.tryEmit(
                        if (targetBlocked) "تم حظر ${contact.displayName}"
                        else "تم إلغاء حظر ${contact.displayName}"
                    )
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "تعذر تحديث حالة الحظر")
                }
            _isActionBusy.value = false
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.deleteContact(contact.id)
                .onSuccess {
                    _events.tryEmit("تم حذف ${contact.displayName} من جهات الاتصال")
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "تعذر حذف جهة الاتصال")
                }
            _isActionBusy.value = false
        }
    }

    fun addContactByHandle(handle: String, onAdded: (Contact) -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.addContactByHandle(handle)
                .onSuccess { contact ->
                    _events.tryEmit("تمت إضافة ${contact.displayName}")
                    onAdded(contact)
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "تعذر إضافة جهة الاتصال")
                }
            _isActionBusy.value = false
        }
    }

    fun openSelfChat(profile: UserProfile, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.getOrCreateSelfChat(profile)
                .onSuccess { chatId -> onOpened(chatId) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر فتح المحادثة") }
            _isActionBusy.value = false
        }
    }

    fun openDirectChat(profile: UserProfile, contact: Contact, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.getOrCreateDirectChat(profile, contact)
                .onSuccess { chatId -> onOpened(chatId) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر فتح المحادثة") }
            _isActionBusy.value = false
        }
    }

    fun createSecretChat(
        profile: UserProfile,
        contact: Contact,
        disappearingSeconds: Long = 60L,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createSecretChat(profile, contact, disappearingSeconds)
                .onSuccess { chatId ->
                    _events.tryEmit("🔒 تم بدء محادثة سرية مع ${contact.displayName}")
                    onCreated(chatId)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إنشاء المحادثة السرية") }
            _isActionBusy.value = false
        }
    }

    fun createGroupChat(
        profile: UserProfile,
        title: String,
        members: List<Contact>,
        description: String = "",
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createGroupChat(profile, title, members, description)
                .onSuccess { chatId ->
                    _events.tryEmit("تم إنشاء مجموعة \"$title\"")
                    onCreated(chatId)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إنشاء المجموعة") }
            _isActionBusy.value = false
        }
    }

    fun createChannelChat(
        profile: UserProfile,
        title: String,
        description: String,
        subscribers: List<Contact>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createChannelChat(profile, title, description, subscribers)
                .onSuccess { chatId ->
                    _events.tryEmit("تم إنشاء قناة \"$title\"")
                    onCreated(chatId)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إنشاء القناة") }
            _isActionBusy.value = false
        }
    }

    fun toggleChatPin(chat: ChatThread) {
        val pinned = currentUserId in chat.pinnedBy
        viewModelScope.launch {
            repository.toggleChatFlag(chat, "pinnedBy", !pinned)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث التثبيت") }
        }
    }

    fun toggleChatMute(chat: ChatThread) {
        val muted = currentUserId in chat.mutedBy
        viewModelScope.launch {
            repository.toggleChatFlag(chat, "mutedBy", !muted)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث الكتم") }
        }
    }

    fun toggleChatArchive(chat: ChatThread) {
        val archived = currentUserId in chat.archivedBy
        viewModelScope.launch {
            repository.toggleChatFlag(chat, "archivedBy", !archived)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث الأرشفة") }
        }
    }

    fun postStatus(
        profile: UserProfile,
        text: String,
        colorHex: String,
        contactList: List<Contact>,
        onPosted: () -> Unit = {}
    ) = postRichStatus(profile, text, colorHex, contactList, "text", null, null, onPosted)

    fun postRichStatus(
        profile: UserProfile,
        text: String,
        colorHex: String,
        contactList: List<Contact>,
        mediaType: String,
        mediaBase64: String?,
        videoUri: String?,
        onPosted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.postRichStatus(profile, text, colorHex, contactList, mediaType, mediaBase64, videoUri)
                .onSuccess {
                    _events.tryEmit("تم نشر الحالة بنجاح")
                    onPosted()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر نشر الحالة") }
            _isActionBusy.value = false
        }
    }

    fun replyToStatus(
        myProfile: UserProfile,
        status: StatusUpdate,
        replyText: String,
        onReplied: (chatId: String) -> Unit = {}
    ) {
        val clean = replyText.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val contact = Contact(
                id = status.userId,
                contactUid = status.userId,
                handle = status.authorName.lowercase().replace(" ", "_"),
                displayName = status.authorName
            )
            repository.getOrCreateDirectChat(myProfile, contact)
                .onSuccess { chatId ->
                    val chat = ChatThread(
                        id = chatId,
                        chatType = "direct",
                        memberUids = listOf(myProfile.uid, status.userId).distinct()
                    )
                    repository.sendRichMessage(
                        chat = chat,
                        senderName = myProfile.displayName,
                        draft = MessageContentDraft(
                            messageType = "text",
                            text = "رد على حالتك (${status.text.take(40)}): $clean"
                        )
                    )
                    _events.tryEmit("تم إرسال الرد على الحالة")
                    onReplied(chatId)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إرسال الرد") }
        }
    }

    fun markStatusSeen(status: StatusUpdate) {
        viewModelScope.launch {
            repository.markStatusSeen(status)
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onSuccess { _events.tryEmit("تم حذف الحالة") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر حذف الحالة") }
        }
    }

    fun startCall(
        profile: UserProfile,
        receiverUid: String,
        receiverName: String,
        callType: String
    ) {
        viewModelScope.launch {
            repository.startCall(profile, receiverUid, receiverName, callType)
                .onSuccess { call -> _activeCall.value = call }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر بدء المكالمة") }
        }
    }

    fun endActiveCall(durationSeconds: Long) {
        val call = _activeCall.value ?: return
        _activeCall.value = null
        viewModelScope.launch {
            repository.endCall(call.id, durationSeconds)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر حفظ سجل المكالمة") }
        }
    }

    fun deleteCall(callId: String) {
        viewModelScope.launch {
            repository.deleteCall(callId)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر حذف سجل المكالمة") }
        }
    }

    // --- UNIFIED SOCIAL PLATFORM ACTIONS ---

    fun observePostComments(postId: String): Flow<List<SocialComment>> =
        repository.observePostComments(postId)
            .catch { emit(emptyList()) }

    fun createSocialPost(
        author: UserProfile,
        sectionType: String,
        caption: String,
        mediaImagesBase64: List<String> = emptyList(),
        videoUri: String? = null,
        reelAudioTitle: String? = null,
        groupId: String? = null,
        groupName: String? = null,
        categoryTag: String = "عام",
        extendedMeta: PostExtendedMeta? = null,
        onPosted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createSocialPost(
                author = author,
                sectionType = sectionType,
                caption = caption,
                mediaImagesBase64 = mediaImagesBase64,
                videoUri = videoUri,
                reelAudioTitle = reelAudioTitle,
                groupId = groupId,
                groupName = groupName,
                categoryTag = categoryTag
            ).onSuccess { created ->
                if (extendedMeta != null) {
                    themePreferences.updatePostExtendedMeta(created.id) {
                        extendedMeta.copy(postId = created.id)
                    }
                }
                _events.tryEmit(if (extendedMeta?.isDraft == true) "تم حفظ المسودة 📝" else "تم النشر بنجاح ✨")
                onPosted()
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "تعذر إتمام النشر")
            }
            _isActionBusy.value = false
        }
    }

    fun togglePostReaction(post: SocialPost, reactionKey: String = "❤️") {
        viewModelScope.launch {
            repository.togglePostReaction(post, reactionKey)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث التفاعل") }
        }
    }

    fun toggleSavePost(post: SocialPost) {
        viewModelScope.launch {
            val saving = currentUserId !in post.savedBy
            repository.toggleSavePost(post)
                .onSuccess {
                    _events.tryEmit(if (saving) "تم الحفظ في ملفك الشخصي" else "تمت الإزالة من المحفوظات")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر حفظ المنشور") }
        }
    }

    fun addSocialComment(post: SocialPost, author: UserProfile, text: String, onAdded: () -> Unit = {}) {
        if (MadarUtilities.containsBlockedKeyword(text, offensiveKeywords.value)) {
            _events.tryEmit("تم حجب التعليق لاحتوائه على كلمة محظورة 🚫")
            return
        }
        viewModelScope.launch {
            repository.addSocialComment(post, author, text)
                .onSuccess { onAdded() }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إرسال التعليق") }
        }
    }

    fun voteSocialPostPoll(postId: String, optionIdx: Int) {
        viewModelScope.launch {
            themePreferences.updatePostExtendedMeta(postId) { meta ->
                val votes = meta.pollVotes.toMutableMap()
                val key = optionIdx.toString()
                votes[key] = (votes[key] ?: 0L) + 1L
                meta.copy(pollVotes = votes)
            }
            _events.tryEmit("تم تسجيل صوتك في الاستطلاع")
        }
    }

    fun sharePostToChat(post: SocialPost, chat: ChatThread, senderName: String, onShared: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.sharePostToChat(post, chat, senderName)
                .onSuccess {
                    _events.tryEmit("تمت المشاركة في الدردشة")
                    onShared(chat.id)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر المشاركة في الدردشة") }
        }
    }

    fun crossPostToSection(post: SocialPost, targetSection: String, author: UserProfile, onShared: () -> Unit = {}) {
        viewModelScope.launch {
            repository.crossPostToSection(post, targetSection, author)
                .onSuccess {
                    val label = when (targetSection) {
                        "media" -> "قسم الصور"
                        "reel" -> "قسم الريلز"
                        else -> "قسم المجتمع"
                    }
                    _events.tryEmit("تمت مشاركة المنشور إلى $label")
                    onShared()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر مشاركة المنشور") }
        }
    }

    fun deleteSocialPost(postId: String) {
        viewModelScope.launch {
            repository.deleteSocialPost(postId)
                .onSuccess { _events.tryEmit("تم حذف المنشور") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر حذف المنشور") }
        }
    }

    fun createSocialStory(
        author: UserProfile,
        mediaType: String,
        text: String,
        backgroundHex: String = "#0B2559",
        imageBase64: String? = null,
        videoUri: String? = null,
        extendedMeta: StoryExtendedMeta? = null,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createSocialStory(author, mediaType, text, backgroundHex, imageBase64, videoUri)
                .onSuccess {
                    if (extendedMeta != null) {
                        val latestId = repository.observeSocialStories().firstOrNull()
                            ?.firstOrNull { it.authorId == author.uid }?.id
                        if (!latestId.isNullOrBlank()) {
                            themePreferences.updateStoryExtendedMeta(latestId) {
                                extendedMeta.copy(storyId = latestId)
                            }
                        }
                    }
                    _events.tryEmit("تم نشر القصة بنجاح")
                    onCreated()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر نشر القصة") }
            _isActionBusy.value = false
        }
    }

    fun voteStoryPoll(storyId: String, optionIdx: Int) {
        viewModelScope.launch {
            themePreferences.updateStoryExtendedMeta(storyId) { meta ->
                val votes = meta.pollVotes.toMutableMap()
                val key = optionIdx.toString()
                votes[key] = (votes[key] ?: 0L) + 1L
                meta.copy(pollVotes = votes)
            }
        }
    }

    fun submitStoryQaAnswer(storyId: String, answerText: String) {
        val clean = answerText.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            themePreferences.updateStoryExtendedMeta(storyId) { meta ->
                meta.copy(qaAnswers = (meta.qaAnswers + clean).takeLast(12))
            }
            _events.tryEmit("تم إرسال إجابتك لصاحب القصة ✨")
        }
    }

    fun markSocialStorySeen(story: SocialStory) {
        viewModelScope.launch { repository.markSocialStorySeen(story) }
    }

    fun deleteSocialStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteSocialStory(storyId)
                .onSuccess { _events.tryEmit("تم حذف القصة") }
        }
    }

    fun createSocialGroup(
        creator: UserProfile,
        name: String,
        description: String,
        category: String = "عام",
        coverHex: String = "#1D4ED8",
        onCreated: (SocialGroup) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createSocialGroup(creator, name, description, category, coverHex)
                .onSuccess { grp ->
                    _events.tryEmit("تم إنشاء مجموعة \"${grp.name}\"")
                    onCreated(grp)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إنشاء المجموعة") }
            _isActionBusy.value = false
        }
    }

    fun toggleJoinSocialGroup(group: SocialGroup) {
        viewModelScope.launch {
            val joining = currentUserId !in group.memberUids
            repository.toggleJoinSocialGroup(group)
                .onSuccess {
                    _events.tryEmit(if (joining) "انضممت إلى ${group.name}" else "غادرت ${group.name}")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث العضوية") }
        }
    }

    fun toggleFollowUser(follower: UserProfile, targetUid: String, targetName: String, targetHandle: String) {
        viewModelScope.launch {
            repository.toggleFollowUser(follower, targetUid, targetName, targetHandle)
                .onSuccess { nowFollowing ->
                    _events.tryEmit(if (nowFollowing) "تمت متابعة $targetName" else "تم إلغاء متابعة $targetName")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تحديث المتابعة") }
        }
    }

    // --- UNIFIED 4-PLATFORM EXTENDED ACTIONS ---

    fun addChatFolder(title: String, filterType: String) {
        viewModelScope.launch {
            themePreferences.addCustomChatFolder(title, filterType)
            _events.tryEmit("تم إنشاء مجلد \"$title\"")
        }
    }

    fun toggleLockedChat(chatId: String, lock: Boolean) {
        viewModelScope.launch {
            themePreferences.toggleLockedChat(chatId, lock)
            _events.tryEmit(if (lock) "تم قفل المحادثة 🔐" else "تم فتح قفل المحادثة")
        }
    }

    fun setLockedChatsSecretCode(code: String?) {
        viewModelScope.launch {
            themePreferences.setLockedChatsSecretCode(code)
            _events.tryEmit(if (code.isNullOrBlank()) "تم إزالة الكود السري للدردشات" else "تم تعيين الكود السري للمحادثات المقفلة")
        }
    }

    fun switchAccount(targetUid: String) {
        viewModelScope.launch {
            val switched = themePreferences.switchRegisteredAccount(targetUid)
            _events.tryEmit(if (switched != null) "تم التبديل إلى @${switched.handle}" else "تعذر التبديل للحساب")
        }
    }

    fun createCallScheduleEvent(title: String, location: String) {
        viewModelScope.launch {
            themePreferences.addScheduledEvent(
                scopeId = "global",
                title = title,
                description = "مكالمة صوتية/مرئية مجدولة",
                location = location,
                eventAtMillis = System.currentTimeMillis() + 3_600_000L,
                creatorUid = currentUserId,
                eventType = "voice_chat"
            )
            _events.tryEmit("تمت جدولة المكالمة الجماعية 📞")
        }
    }

    fun toggleEventRsvp(eventId: String) {
        viewModelScope.launch { themePreferences.toggleEventRsvp(eventId, currentUserId) }
    }

    fun updatePrivacySettings(transform: (PrivacySettings) -> PrivacySettings) {
        viewModelScope.launch { themePreferences.updatePrivacySettings(transform) }
    }

    fun addConnectedSession(deviceName: String, platform: String, locationLabel: String) {
        viewModelScope.launch {
            themePreferences.addConnectedSession(deviceName, platform, locationLabel)
            _events.tryEmit("تم ربط الجهاز: $deviceName")
        }
    }

    fun terminateSession(sessionId: String) {
        viewModelScope.launch {
            themePreferences.terminateSession(sessionId)
            _events.tryEmit("تم إنهاء الجلسة")
        }
    }

    fun terminateAllOtherSessions() {
        viewModelScope.launch {
            themePreferences.terminateAllOtherSessions()
            _events.tryEmit("تم تسجيل الخروج من جميع الجلسات الأخرى")
        }
    }

    fun updateOffensiveKeywords(keywords: List<String>) {
        viewModelScope.launch {
            themePreferences.updateOffensiveKeywords(keywords)
            _events.tryEmit("تم تحديث قائمة الكلمات المحظورة")
        }
    }

    fun toggleCloseFriend(uid: String) {
        viewModelScope.launch { themePreferences.toggleCloseFriend(uid) }
    }

    fun toggleRestrictedUser(uid: String) {
        viewModelScope.launch { themePreferences.toggleRestrictedUser(uid) }
    }

    fun toggleMutedUser(uid: String) {
        viewModelScope.launch { themePreferences.toggleMutedUser(uid) }
    }

    fun clearLocalCaches() {
        viewModelScope.launch {
            repository.clearLocalCaches()
                .onSuccess { freedKb -> _events.tryEmit("تم تنظيف ذاكرة التخزين المؤقت ($freedKb كيلوبايت) ✨") }
                .onFailure { _events.tryEmit("تعذر تنظيف الذاكرة") }
        }
    }

    suspend fun exportBackupJson(): String = themePreferences.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            themePreferences.importBackupJson(rawJson)
                .onSuccess { _events.tryEmit("تم استيراد النسخة الاحتياطية بنجاح") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "ملف غير صالح") }
        }
    }

    fun publishFriendNote(author: UserProfile, text: String, musicTitle: String? = null) {
        viewModelScope.launch {
            themePreferences.publishFriendNote(author.uid, author.displayName, text, musicTitle)
            _events.tryEmit("تم نشر ملاحظتك لمدة 24 ساعة ✨")
        }
    }

    fun addSocialPage(page: SocialPage) {
        viewModelScope.launch {
            themePreferences.addSocialPage(page)
            _events.tryEmit("تم إنشاء صفحة \"${page.name}\"")
        }
    }

    fun updateSocialPage(pageId: String, transform: (SocialPage) -> SocialPage) {
        viewModelScope.launch { themePreferences.updateSocialPage(pageId, transform) }
    }

    fun addMarketplaceItem(item: MarketplaceItem) {
        viewModelScope.launch {
            themePreferences.addMarketplaceItem(item)
            _events.tryEmit("تم نشر العرض في المتجر ✨")
        }
    }

    fun savePostToCollection(collectionName: String, postId: String) {
        viewModelScope.launch {
            themePreferences.savePostToCollection(collectionName, postId)
            _events.tryEmit("تم الحفظ في مجموعة \"$collectionName\"")
        }
    }

    fun addStoryToHighlight(title: String, emoji: String, storyId: String) {
        viewModelScope.launch {
            themePreferences.addStoryToHighlight(title, emoji, storyId)
            _events.tryEmit("تمت إضافة القصة إلى \"$title\"")
        }
    }

    fun editSocialPost(post: SocialPost, newCaption: String, newCategory: String = post.categoryTag) {
        viewModelScope.launch {
            repository.editSocialPost(post, newCaption, newCategory)
                .onSuccess { _events.tryEmit("تم تعديل المنشور") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر تعديل المنشور") }
        }
    }

    fun archiveOrDeletePostWithBackup(post: SocialPost) {
        viewModelScope.launch {
            themePreferences.addDeletedPostBackup(
                DeletedPostBackup(
                    id = post.id,
                    sectionType = post.sectionType,
                    caption = post.caption,
                    categoryTag = post.categoryTag,
                    deletedAtMillis = System.currentTimeMillis()
                )
            )
            repository.deleteSocialPost(post.id)
                .onSuccess { _events.tryEmit("تم نقل المنشور إلى المحذوفات مؤخراً") }
        }
    }

    fun restoreDeletedPost(backup: DeletedPostBackup, author: UserProfile) {
        viewModelScope.launch {
            repository.createSocialPost(author, backup.sectionType, backup.caption, categoryTag = backup.categoryTag)
                .onSuccess {
                    themePreferences.removeDeletedPostBackup(backup.id)
                    _events.tryEmit("تمت استعادة المنشور إلى ملفك ♻️")
                }
        }
    }

    fun updatePostMeta(postId: String, transform: (PostExtendedMeta) -> PostExtendedMeta) {
        viewModelScope.launch { themePreferences.updatePostExtendedMeta(postId, transform) }
    }

    fun updateStoryMeta(storyId: String, transform: (StoryExtendedMeta) -> StoryExtendedMeta) {
        viewModelScope.launch { themePreferences.updateStoryExtendedMeta(storyId, transform) }
    }

    fun updateUserProfileExtras(transform: (UserProfileExtras) -> UserProfileExtras) {
        viewModelScope.launch {
            themePreferences.updateUserProfileExtras(transform)
            _events.tryEmit("تم تحديث إعدادات الحساب الاحترافية")
        }
    }

    fun respondFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            themePreferences.respondFriendRequest(requestId, accept)
            _events.tryEmit(if (accept) "تم قبول طلب الصداقة" else "تمت إزالة الطلب")
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
