package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ChatDataSource
import com.example.data.model.CallRecord
import com.example.data.model.ChatThread
import com.example.data.model.Contact
import com.example.data.model.StatusUpdate
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChatFilter(val labelAr: String) {
    ALL("الكل"),
    UNREAD("غير مقروءة"),
    GROUPS("المجموعات"),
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

    val readReceiptsEnabled: StateFlow<Boolean> = themePreferences.readReceiptsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val enterToSend: StateFlow<Boolean> = themePreferences.enterToSend
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val webSocketUrl: StateFlow<String> = themePreferences.webSocketUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), "")

    val webSocketEnabled: StateFlow<Boolean> = themePreferences.webSocketEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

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

    fun setReadReceipts(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setReadReceiptsEnabled(enabled) }
    }

    fun setEnterToSend(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setEnterToSend(enabled) }
    }

    fun setWebSocketConfig(url: String, enabled: Boolean) {
        viewModelScope.launch { themePreferences.setWebSocketConfig(url, enabled) }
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

    fun createGroupChat(
        profile: UserProfile,
        title: String,
        members: List<Contact>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createGroupChat(profile, title, members)
                .onSuccess { chatId ->
                    _events.tryEmit("تم إنشاء مجموعة \"$title\"")
                    onCreated(chatId)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر إنشاء المجموعة") }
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
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.postStatus(profile, text, colorHex, contactList)
                .onSuccess {
                    _events.tryEmit("تم نشر الحالة")
                    onPosted()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "تعذر نشر الحالة") }
            _isActionBusy.value = false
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

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
