package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.local.ThemePreferences
import com.example.data.model.CallSession
import com.example.data.model.ContactEntry
import com.example.data.model.Conversation
import com.example.data.model.DirectoryUser
import com.example.data.model.PrivateUserSettings
import com.example.data.model.StatusPost
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.CallSignalingRepository
import com.example.data.repository.MessagingRepository
import com.example.data.repository.StatusRepository
import com.example.data.repository.UserRepository
import com.example.media.WebRtcMediaController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val currentUserId: String,
    private val userRepo: UserRepository,
    private val messagingRepo: MessagingRepository,
    private val statusRepo: StatusRepository,
    private val callRepo: CallSignalingRepository,
    private val themePrefs: ThemePreferences,
    private val webRtcController: WebRtcMediaController
) : ViewModel() {

    val myProfile: StateFlow<UiState<UserProfile?>> = userRepo.observeMyProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Profile error", root)
            emit(UiState.Error(root.localizedMessage ?: "Erro ao carregar perfil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val privateSettings: StateFlow<PrivateUserSettings?> = userRepo.observePrivateSettings(currentUserId)
        .catch { err ->
            unwrapFirestoreError(err)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val conversations: StateFlow<UiState<List<Conversation>>> = messagingRepo.observeConversations(currentUserId)
        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Conversations error", root)
            emit(UiState.Error(root.localizedMessage ?: "Erro ao carregar conversas"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val contacts: StateFlow<List<ContactEntry>> = userRepo.observeContacts(currentUserId)
        .catch { err -> unwrapFirestoreError(err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val directoryUsers: StateFlow<List<DirectoryUser>> = userRepo.observeDirectoryUsers()
        .catch { err -> unwrapFirestoreError(err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val statuses: StateFlow<List<StatusPost>> = statusRepo.observeVisibleStatuses(currentUserId)
        .catch { err -> unwrapFirestoreError(err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val calls: StateFlow<List<CallSession>> = callRepo.observeMyCalls(currentUserId)
        .catch { err -> unwrapFirestoreError(err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            userRepo.setOnlineStatus(true)
        }
        viewModelScope.launch {
            myProfile.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val p = state.data
                    themePrefs.saveAppearance(
                        themePreset = p.themePreset,
                        accentColorHex = p.accentColorHex,
                        wallpaperId = p.wallpaperId,
                        textScale = p.textScale.toFloat(),
                        notificationSound = p.notificationSound
                    )
                }
            }
        }
        viewModelScope.launch {
            privateSettings.collect { priv ->
                if (priv != null) {
                    // Sync PIN lock enable state
                    if (!priv.pinLockEnabled) {
                        themePrefs.savePinLock(false, "")
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun completeOnboarding(
        displayName: String,
        username: String,
        phone: String,
        bio: String,
        avatarBase64: String?
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepo.createOrUpdateOnboardingProfile(displayName, username, phone, bio, avatarBase64)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Conta Mensagem configurada com sucesso!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Falha ao salvar cadastro."
            }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        statusText: String,
        avatarBase64: String?
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepo.updateProfileDetails(displayName, username, bio, statusText, avatarBase64)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Perfil atualizado."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Erro ao atualizar perfil."
            }
        }
    }

    fun updatePrivacy(privacyPhoto: String, privacyStatus: String, privacyLastSeen: String) {
        viewModelScope.launch {
            val res = userRepo.updatePrivacyPreferences(privacyPhoto, privacyStatus, privacyLastSeen)
            res.onSuccess { _feedbackMessage.value = "Preferências de privacidade salvas." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Erro ao salvar privacidade." }
        }
    }

    fun updateAppearance(
        themePreset: String,
        accentColorHex: String,
        wallpaperId: String,
        textScale: Float,
        notificationSound: String
    ) {
        viewModelScope.launch {
            themePrefs.saveAppearance(themePreset, accentColorHex, wallpaperId, textScale, notificationSound)
            val res = userRepo.updateAppearancePreferences(
                themePreset, accentColorHex, wallpaperId, textScale, notificationSound
            )
            res.onFailure { _feedbackMessage.value = it.localizedMessage ?: "Erro ao sincronizar tema." }
        }
    }

    fun updatePinLock(enabled: Boolean, pinCode: String, biometricEnabled: Boolean) {
        viewModelScope.launch {
            themePrefs.savePinLock(enabled, pinCode)
            val res = userRepo.updateSecuritySettings(enabled, pinCode, biometricEnabled)
            res.onSuccess {
                _feedbackMessage.value = if (enabled) "Bloqueio por PIN ativado." else "Segurança atualizada."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Erro ao atualizar segurança."
            }
        }
    }

    fun addContact(user: DirectoryUser) {
        viewModelScope.launch {
            val res = userRepo.addContact(user)
            res.onSuccess { _feedbackMessage.value = "${user.displayName} adicionado aos contatos." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Erro ao adicionar contato." }
        }
    }

    fun toggleFavoriteContact(contact: ContactEntry) {
        viewModelScope.launch {
            userRepo.toggleFavoriteContact(contact.contactUid, !contact.favorite)
        }
    }

    fun toggleBlockContact(contact: ContactEntry) {
        viewModelScope.launch {
            val next = !contact.blocked
            userRepo.toggleBlockContact(contact.contactUid, next).onSuccess {
                _feedbackMessage.value = if (next) "Contato bloqueado." else "Contato desbloqueado."
            }
        }
    }

    fun removeContact(contactId: String) {
        viewModelScope.launch {
            userRepo.removeContact(contactId).onSuccess {
                _feedbackMessage.value = "Contato removido."
            }
        }
    }

    fun openDirectChat(
        peerUid: String,
        peerName: String,
        peerAvatar: String?,
        onConversationReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Você"
            messagingRepo.getOrCreateDirectConversation(currentUserId, myName, peerUid, peerName, peerAvatar)
                .onSuccess { convId -> onConversationReady(convId) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Erro ao abrir conversa." }
        }
    }

    fun createRoom(
        type: String,
        title: String,
        description: String,
        selectedContacts: List<ContactEntry>,
        allowMemberMessages: Boolean,
        allowMemberInvites: Boolean,
        onRoomCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Você"
            val names = mutableMapOf(currentUserId to myName)
            selectedContacts.forEach { names[it.contactUid] = it.displayName }
            messagingRepo.createRoom(
                type = type,
                title = title,
                description = description,
                participantUids = selectedContacts.map { it.contactUid },
                participantNames = names,
                allowMemberMessages = allowMemberMessages,
                allowMemberInvites = allowMemberInvites
            ).onSuccess { id ->
                _feedbackMessage.value = "Criado com sucesso!"
                onRoomCreated(id)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Erro ao criar sala."
            }
        }
    }

    fun togglePinConversation(conversation: Conversation) {
        viewModelScope.launch { messagingRepo.togglePinConversation(conversation) }
    }

    fun toggleFavoriteConversation(conversation: Conversation) {
        viewModelScope.launch { messagingRepo.toggleFavoriteConversation(conversation) }
    }

    fun publishStatus(
        contentType: String,
        text: String,
        emoji: String,
        bgColorHex: String,
        mediaBase64: String?
    ) {
        viewModelScope.launch {
            val profile = (myProfile.value as? UiState.Success)?.data
            val authorName = profile?.displayName ?: "Você"
            val contactUids = contacts.value.filter { !it.blocked }.map { it.contactUid }
            statusRepo.publishStatus(
                authorName = authorName,
                authorAvatarBase64 = profile?.avatarBase64,
                contactUids = contactUids,
                contentType = contentType,
                text = text,
                emoji = emoji,
                bgColorHex = bgColorHex,
                mediaBase64 = mediaBase64
            ).onSuccess {
                _feedbackMessage.value = "Status publicado por 24h!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Erro ao publicar status."
            }
        }
    }

    fun markStatusViewed(status: StatusPost, emoji: String? = null) {
        viewModelScope.launch { statusRepo.markViewedAndReact(status, emoji) }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch { statusRepo.deleteStatus(statusId) }
    }

    fun initiateCall(
        calleeId: String,
        calleeName: String,
        participantUids: List<String>,
        callType: String,
        onCallStarted: (String) -> Unit
    ) {
        viewModelScope.launch {
            val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Você"
            val offer = webRtcController.buildLocalSdpOffer(callType == "video")
            val candidate = webRtcController.buildSampleIceCandidate()
            callRepo.startCall(
                callerName = myName,
                calleeId = calleeId,
                calleeName = calleeName,
                participantUids = participantUids,
                callType = callType,
                sdpOffer = offer,
                initialCandidate = candidate
            ).onSuccess { callId ->
                onCallStarted(callId)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Erro ao iniciar chamada."
            }
        }
    }

    fun answerIncomingCall(callId: String, isVideo: Boolean, onAnswered: () -> Unit) {
        viewModelScope.launch {
            val answer = webRtcController.buildLocalSdpAnswer(isVideo)
            callRepo.answerCall(callId, answer).onSuccess { onAnswered() }
        }
    }

    fun declineIncomingCall(callId: String) {
        viewModelScope.launch {
            callRepo.endCall(callId, "declined", 0L)
        }
    }

    override fun onCleared() {
        super.onCleared()
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
