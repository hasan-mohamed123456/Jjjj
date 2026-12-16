package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.WatsChatRepository
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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

class ChatDetailViewModel(
    private val repository: WatsChatRepository,
    val currentUserId: String,
    val chatId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _replyingTo = MutableStateFlow<ChatMessage?>(null)
    val replyingTo: StateFlow<ChatMessage?> = _replyingTo.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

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

    val messages: StateFlow<UiState<List<ChatMessage>>> = repository.observeMessages(currentUserId, chatId)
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

    fun setReplyTarget(message: ChatMessage?) {
        _replyingTo.value = message
    }

    fun markRead(chatThread: ChatThread, currentMessages: List<ChatMessage>, readReceiptsEnabled: Boolean) {
        if (!readReceiptsEnabled) return
        viewModelScope.launch {
            repository.markChatRead(chatThread, currentMessages)
        }
    }

    fun sendText(chatThread: ChatThread, senderName: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSending.value) return
        val reply = _replyingTo.value
        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(
                chat = chatThread,
                senderName = senderName,
                text = trimmed,
                replyTo = reply
            ).onSuccess {
                _replyingTo.value = null
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "تعذر إرسال الرسالة")
            }
            _isSending.value = false
        }
    }

    fun sendImage(chatThread: ChatThread, senderName: String, caption: String, imageBase64: String) {
        if (_isSending.value) return
        val reply = _replyingTo.value
        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(
                chat = chatThread,
                senderName = senderName,
                text = caption.trim(),
                imageBase64 = imageBase64,
                replyTo = reply
            ).onSuccess {
                _replyingTo.value = null
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "تعذر إرسال الصورة")
            }
            _isSending.value = false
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
