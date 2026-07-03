package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.ImoRepository
import com.example.data.network.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class ActiveCallState(
    val callId: String,
    val contactId: String,
    val contactName: String,
    val contactPictureUrl: String = "",
    val callType: String, // VOICE, VIDEO
    val status: String, // CALLING, RINGING, CONNECTING, CONNECTED, DISCONNECTED
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isCameraFront: Boolean = true,
    val durationSeconds: Int = 0,
    val isScreenSharing: Boolean = false,
    val isLowBandwidthMode: Boolean = false
)

class ImoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ImoRepository(application)
    private var callTimerJob: Job? = null

    // Flows from Repository
    val currentUser = repository.currentUser.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    val chats = repository.allChats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val contacts = repository.allContacts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val favoriteContacts = repository.favoriteContacts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val blockedContacts = repository.blockedContacts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val callHistory = repository.callHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val activeStatuses = repository.activeStatuses.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val appSettings = repository.appSettings.map { it ?: AppSettingsEntity() }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettingsEntity()
    )

    // UI Local state
    val activeCallState = MutableStateFlow<ActiveCallState?>(null)
    val replyingToMessage = MutableStateFlow<MessageEntity?>(null)
    val editingMessage = MutableStateFlow<MessageEntity?>(null)
    val syncStatus = MutableStateFlow("Synced") // Synced, Syncing..., Error, Offline
    val isSearching = MutableStateFlow(false)
    val searchQuery = MutableStateFlow("")

    fun getMessages(chatId: String): Flow<List<MessageEntity>> {
        return repository.getMessages(chatId)
    }

    // Auth
    fun loginWithMobile(phone: String, otp: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.loginWithMobile(phone, otp)
            viewModelScope.launch(Dispatchers.Main) {
                when (result) {
                    is NetworkResult.Success -> {
                        onSuccess()
                    }
                    is NetworkResult.Error -> {
                        onError(result.message)
                    }
                    else -> onError("Unknown login error")
                }
            }
        }
    }

    fun loginWithEmail(email: String, psw: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.loginWithEmail(email, psw)
            viewModelScope.launch(Dispatchers.Main) {
                when (result) {
                    is NetworkResult.Success -> {
                        onSuccess()
                    }
                    is NetworkResult.Error -> {
                        onError(result.message)
                    }
                    else -> onError("Unknown login error")
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.logout()
        }
    }

    // Messaging actions
    fun sendMessage(
        chatId: String,
        content: String,
        type: String = "TEXT",
        mediaUrl: String = "",
        replyToId: String? = null,
        replyToText: String? = null,
        lat: Double = 0.0,
        lng: Double = 0.0,
        fileName: String = "",
        fileSize: String = "",
        duration: Int = 0
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.sendMessage(
                chatId = chatId,
                content = content,
                messageType = type,
                mediaUrl = mediaUrl,
                replyToId = replyToId,
                replyToText = replyToText,
                lat = lat,
                lng = lng,
                fileName = fileName,
                fileSize = fileSize,
                duration = duration
            )
        }
        replyingToMessage.value = null
    }

    fun startEditMessage(message: MessageEntity) {
        editingMessage.value = message
    }

    fun saveEditedMessage(messageId: String, newContent: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.editMessage(messageId, newContent)
        }
        editingMessage.value = null
    }

    fun cancelEdit() {
        editingMessage.value = null
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteMessage(messageId)
        }
    }

    fun markChatAsRead(chatId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markChatAsRead(chatId)
        }
    }

    // Contact actions
    fun addContact(name: String, phone: String, email: String, username: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addContact(name, phone, email, username)
        }
    }

    fun toggleFavoriteContact(contactId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleFavoriteContact(contactId)
        }
    }

    fun toggleBlockContact(contactId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleBlockContact(contactId)
        }
    }

    // Voice & Video Call actions (Signaling simulations)
    fun startCall(contactId: String, callType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val contact = repository.contactDao.getContactById(contactId)
            val name = contact?.name ?: "Unknown Contact"
            val pic = contact?.profilePictureUrl ?: ""

            viewModelScope.launch(Dispatchers.Main) {
                activeCallState.value = ActiveCallState(
                    callId = "call_session_" + UUID.randomUUID().toString().take(6),
                    contactId = contactId,
                    contactName = name,
                    contactPictureUrl = pic,
                    callType = callType,
                    status = "CALLING"
                )
            }

            // Simulate WebRTC connection sequence (Calling -> Ringing -> Connecting -> Connected)
            delay(1500)
            if (activeCallState.value != null) {
                activeCallState.value = activeCallState.value?.copy(status = "RINGING")
            }
            delay(2000)
            if (activeCallState.value != null) {
                activeCallState.value = activeCallState.value?.copy(status = "CONNECTING")
            }
            delay(1500)
            if (activeCallState.value != null) {
                activeCallState.value = activeCallState.value?.copy(status = "CONNECTED")
                startCallTimer()
            }
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch(Dispatchers.Main) {
            while (activeCallState.value?.status == "CONNECTED") {
                delay(1000)
                activeCallState.value = activeCallState.value?.let {
                    it.copy(durationSeconds = it.durationSeconds + 1)
                }
            }
        }
    }

    fun toggleMute() {
        activeCallState.value = activeCallState.value?.let {
            it.copy(isMuted = !it.isMuted)
        }
    }

    fun toggleSpeaker() {
        activeCallState.value = activeCallState.value?.let {
            it.copy(isSpeakerOn = !it.isSpeakerOn)
        }
    }

    fun toggleCamera() {
        activeCallState.value = activeCallState.value?.let {
            it.copy(isCameraFront = !it.isCameraFront)
        }
    }

    fun toggleScreenShare() {
        activeCallState.value = activeCallState.value?.let {
            it.copy(isScreenSharing = !it.isScreenSharing)
        }
    }

    fun toggleLowBandwidthMode() {
        activeCallState.value = activeCallState.value?.let {
            it.copy(isLowBandwidthMode = !it.isLowBandwidthMode)
        }
    }

    fun endCall() {
        callTimerJob?.cancel()
        val currentCall = activeCallState.value
        if (currentCall != null) {
            activeCallState.value = currentCall.copy(status = "DISCONNECTED")
            
            // Save call history record in background Room DB
            viewModelScope.launch(Dispatchers.IO) {
                repository.addCall(
                    contactId = currentCall.contactId,
                    callType = currentCall.callType,
                    direction = "OUTGOING",
                    durationSeconds = currentCall.durationSeconds,
                    wasConnected = currentCall.durationSeconds > 0
                )
                delay(1000)
                viewModelScope.launch(Dispatchers.Main) {
                    activeCallState.value = null
                }
            }
        }
    }

    fun clearCallHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearCallHistory()
        }
    }

    // Status post/expiry actions
    fun addStatus(statusType: String, content: String, caption: String = "", bgColorHex: String = "#0D1117") {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addStatus(statusType, content, caption, bgColorHex)
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteStatus(statusId)
        }
    }

    // Settings
    fun updateSettings(settings: AppSettingsEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSettings(settings)
        }
    }

    // Sync to Cloudflare D1 and R2
    fun syncCloudflare() {
        viewModelScope.launch(Dispatchers.IO) {
            syncStatus.value = "Syncing..."
            try {
                repository.syncWithCloudflareD1()
                delay(1500)
                syncStatus.value = "Synced"
            } catch (e: Exception) {
                Log.e("SyncCloudflare", "Error syncing", e)
                syncStatus.value = "Error"
                delay(2000)
                syncStatus.value = "Synced"
            }
        }
    }
}
