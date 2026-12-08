package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UiState
import com.example.data.repository.MensagemAiRepository
import com.example.data.repository.MessagingRepository
import com.example.media.AudioPlaybackState
import com.example.media.AudioVoiceManager
import com.example.media.MediaUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val currentUserId: String,
    private val conversationId: String,
    private val myDisplayName: String,
    private val messagingRepo: MessagingRepository,
    private val aiRepo: MensagemAiRepository,
    private val audioManager: AudioVoiceManager
) : ViewModel() {

    val conversation: StateFlow<Conversation?> =
        messagingRepo.observeConversation(conversationId, currentUserId)
            .catch { err -> unwrapFirestoreError(err) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        messagingRepo.observeMessages(conversationId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { err ->
                val root = unwrapFirestoreError(err)
                Log.w(TAG, "Messages error", root)
                emit(UiState.Error(root.localizedMessage ?: "Erro ao carregar mensagens"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val isRecordingAudio: StateFlow<Boolean> = audioManager.isRecording
    val recordingDurationMs: StateFlow<Long> = audioManager.recordingDurationMs
    val liveAmplitudes: StateFlow<List<Long>> = audioManager.liveAmplitudes
    val playbackState: StateFlow<AudioPlaybackState> = audioManager.playbackState

    private val _replyingTo = MutableStateFlow<ChatMessage?>(null)
    val replyingTo: StateFlow<ChatMessage?> = _replyingTo.asStateFlow()

    private val _editingMessage = MutableStateFlow<ChatMessage?>(null)
    val editingMessage: StateFlow<ChatMessage?> = _editingMessage.asStateFlow()

    private val _selectedMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedMessageIds: StateFlow<Set<String>> = _selectedMessageIds.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _aiSuggestions = MutableStateFlow<List<String>>(emptyList())
    val aiSuggestions: StateFlow<List<String>> = _aiSuggestions.asStateFlow()

    private val _aiAssistantDialogText = MutableStateFlow<String?>(null)
    val aiAssistantDialogText: StateFlow<String?> = _aiAssistantDialogText.asStateFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _chatNotice = MutableStateFlow<String?>(null)
    val chatNotice: StateFlow<String?> = _chatNotice.asStateFlow()

    private val _transcribingIds = MutableStateFlow<Set<String>>(emptySet())
    val transcribingIds: StateFlow<Set<String>> = _transcribingIds.asStateFlow()

    init {
        viewModelScope.launch {
            combine(conversation, messagesState) { conv, state ->
                Pair(conv, (state as? UiState.Success)?.data.orEmpty())
            }.collect { (conv, msgs) ->
                if (conv != null && msgs.isNotEmpty()) {
                    messagingRepo.markConversationRead(conv, msgs)
                }
            }
        }
    }

    fun clearNotice() {
        _chatNotice.value = null
    }

    fun clearAiDialog() {
        _aiAssistantDialogText.value = null
    }

    fun setReplyingTo(message: ChatMessage?) {
        _editingMessage.value = null
        _replyingTo.value = message
    }

    fun setEditingMessage(message: ChatMessage?) {
        _replyingTo.value = null
        _editingMessage.value = message
    }

    fun toggleMessageSelection(messageId: String) {
        val current = _selectedMessageIds.value
        _selectedMessageIds.value = if (messageId in current) current - messageId else current + messageId
    }

    fun clearSelection() {
        _selectedMessageIds.value = emptySet()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun sendTextMessage(text: String) {
        val conv = conversation.value ?: return
        val editing = _editingMessage.value
        if (editing != null) {
            viewModelScope.launch {
                messagingRepo.editMessage(conversationId, editing.id, text)
                    .onSuccess { _editingMessage.value = null }
                    .onFailure { _chatNotice.value = it.localizedMessage ?: "Erro ao editar mensagem." }
            }
            return
        }
        val reply = _replyingTo.value
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = conv,
                senderName = myDisplayName,
                text = text,
                messageType = "text",
                replyTo = reply
            ).onSuccess {
                _replyingTo.value = null
                _aiSuggestions.value = emptyList()
            }.onFailure {
                _chatNotice.value = it.localizedMessage ?: "Falha ao enviar mensagem."
            }
        }
    }

    fun sendImageFromUri(context: Context, uri: Uri, caption: String) {
        val conv = conversation.value ?: return
        viewModelScope.launch {
            MediaUtils.encodeImageUriToBase64(context, uri)
                .onSuccess { encoded ->
                    messagingRepo.sendMessage(
                        conversation = conv,
                        senderName = myDisplayName,
                        text = caption,
                        messageType = "image",
                        mediaName = encoded.fileName,
                        mediaMimeType = encoded.mimeType,
                        mediaSizeBytes = encoded.sizeBytes,
                        mediaBase64 = encoded.base64,
                        replyTo = _replyingTo.value
                    ).onSuccess { _replyingTo.value = null }
                        .onFailure { _chatNotice.value = it.localizedMessage ?: "Erro ao enviar foto." }
                }
                .onFailure {
                    _chatNotice.value = it.localizedMessage ?: "Falha ao processar imagem."
                }
        }
    }

    fun sendDocumentFromUri(context: Context, uri: Uri, type: String = "document") {
        val conv = conversation.value ?: return
        viewModelScope.launch {
            MediaUtils.encodeDocumentUriToBase64(context, uri)
                .onSuccess { encoded ->
                    messagingRepo.sendMessage(
                        conversation = conv,
                        senderName = myDisplayName,
                        text = encoded.fileName,
                        messageType = type,
                        mediaName = encoded.fileName,
                        mediaMimeType = encoded.mimeType,
                        mediaSizeBytes = encoded.sizeBytes,
                        mediaBase64 = encoded.base64
                    ).onFailure { _chatNotice.value = it.localizedMessage ?: "Erro ao enviar arquivo." }
                }
                .onFailure {
                    _chatNotice.value = it.localizedMessage ?: "Arquivo muito grande ou inacessível."
                }
        }
    }

    fun sendLocationMessage(locationLabel: String) {
        val conv = conversation.value ?: return
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = conv,
                senderName = myDisplayName,
                text = locationLabel,
                messageType = "location"
            )
        }
    }

    fun sendContactShareMessage(contactName: String, contactUsername: String) {
        val conv = conversation.value ?: return
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = conv,
                senderName = myDisplayName,
                text = "$contactName (@$contactUsername)",
                messageType = "contact"
            )
        }
    }

    fun sendPollMessage(question: String, options: List<String>) {
        val conv = conversation.value ?: return
        if (question.isBlank() || options.size < 2) return
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = conv,
                senderName = myDisplayName,
                text = question,
                messageType = "poll",
                pollQuestion = question.trim(),
                pollOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
            )
        }
    }

    fun startAudioRecording() {
        audioManager.startRecording().onFailure {
            _chatNotice.value = it.localizedMessage ?: "Não foi possível acessar o microfone."
        }
    }

    fun stopAndSendAudioRecording() {
        val conv = conversation.value ?: return
        audioManager.stopRecording().onSuccess { recorded ->
            viewModelScope.launch {
                messagingRepo.sendMessage(
                    conversation = conv,
                    senderName = myDisplayName,
                    text = "Mensagem de voz",
                    messageType = "audio",
                    mediaName = "audio_${System.currentTimeMillis()}.m4a",
                    mediaMimeType = "audio/mp4",
                    mediaSizeBytes = recorded.sizeBytes,
                    mediaBase64 = recorded.base64,
                    audioDurationMs = recorded.durationMs,
                    waveform = recorded.waveform
                ).onFailure {
                    _chatNotice.value = it.localizedMessage ?: "Erro ao enviar áudio."
                }
            }
        }.onFailure {
            _chatNotice.value = it.localizedMessage ?: "Erro ao gravar áudio."
        }
    }

    fun cancelAudioRecording() {
        audioManager.cancelRecording()
    }

    fun toggleAudioPlayback(message: ChatMessage) {
        audioManager.togglePlayPause(message.id, message.mediaBase64)
    }

    fun cycleAudioSpeed() {
        audioManager.cyclePlaybackSpeed()
    }

    fun transcribeVoiceMessage(message: ChatMessage) {
        val base64 = message.mediaBase64 ?: return
        if (message.id in _transcribingIds.value) return
        viewModelScope.launch {
            _transcribingIds.value = _transcribingIds.value + message.id
            aiRepo.transcribeAudioBase64(base64)
                .onSuccess { text ->
                    messagingRepo.attachTranscription(conversationId, message.id, text)
                }
                .onFailure {
                    _chatNotice.value = it.localizedMessage ?: "Falha na transcrição do áudio."
                }
            _transcribingIds.value = _transcribingIds.value - message.id
        }
    }

    fun toggleReaction(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            messagingRepo.toggleReaction(conversationId, message, emoji)
        }
    }

    fun deleteMessage(message: ChatMessage) {
        viewModelScope.launch {
            messagingRepo.softDeleteMessage(conversationId, message.id)
        }
    }

    fun togglePinMessage(message: ChatMessage) {
        viewModelScope.launch {
            messagingRepo.togglePinMessage(conversationId, message)
        }
    }

    fun voteInPoll(message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            messagingRepo.voteInPoll(conversationId, message, optionIndex)
        }
    }

    fun forwardMessageToConversation(targetConversation: Conversation, message: ChatMessage) {
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = targetConversation,
                senderName = myDisplayName,
                text = message.text,
                messageType = message.messageType,
                mediaName = message.mediaName,
                mediaMimeType = message.mediaMimeType,
                mediaSizeBytes = message.mediaSizeBytes,
                mediaBase64 = message.mediaBase64,
                audioDurationMs = message.audioDurationMs,
                waveform = message.waveform,
                forwardedFrom = message.senderName
            ).onSuccess {
                _chatNotice.value = "Mensagem encaminhada para ${targetConversation.title}."
            }
        }
    }

    fun deleteSelectedMessages() {
        val ids = _selectedMessageIds.value
        val msgs = (messagesState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            msgs.filter { it.id in ids && it.senderId == currentUserId }.forEach {
                messagingRepo.softDeleteMessage(conversationId, it.id)
            }
            _selectedMessageIds.value = emptySet()
        }
    }

    // --- Mensagem AI In-Chat Tools ---

    fun generateSmartReplySuggestions() {
        val msgs = (messagesState.value as? UiState.Success)?.data.orEmpty().takeLast(10)
        if (msgs.isEmpty()) return
        viewModelScope.launch {
            _isAiBusy.value = true
            val contextText = msgs.joinToString("\n") { "${it.senderName}: ${it.text}" }
            aiRepo.generateReplySuggestions(contextText)
                .onSuccess { list -> _aiSuggestions.value = list }
                .onFailure { _chatNotice.value = it.localizedMessage ?: "Não foi possível gerar sugestões." }
            _isAiBusy.value = false
        }
    }

    fun summarizeConversationWithAi() {
        val msgs = (messagesState.value as? UiState.Success)?.data.orEmpty().takeLast(40)
        if (msgs.isEmpty()) {
            _chatNotice.value = "Não há mensagens suficientes para resumir."
            return
        }
        viewModelScope.launch {
            _isAiBusy.value = true
            _aiAssistantDialogText.value = "Analisando conversa..."
            val transcript = msgs.joinToString("\n") { "${it.senderName}: ${it.text}" }
            val prompt = "Resuma os pontos principais, decisões e pendências desta conversa em tópicos curtos em português brasileiro:\n\n$transcript"
            aiRepo.streamTransformText(prompt) { partial ->
                _aiAssistantDialogText.value = partial
            }.onFailure { err ->
                _aiAssistantDialogText.value = null
                _chatNotice.value = err.localizedMessage ?: "Erro ao resumir conversa."
            }
            _isAiBusy.value = false
        }
    }

    fun analyzeMessageWithAi(message: ChatMessage, mode: String) {
        viewModelScope.launch {
            _isAiBusy.value = true
            _aiAssistantDialogText.value = "Processando com Mensagem AI..."
            val prompt = when (mode) {
                "translate" -> "Traduza a seguinte mensagem para português brasileiro (ou para inglês se já estiver em português):\n\n\"${message.text}\""
                "explain" -> "Explique de forma clara e objetiva o contexto e significado desta mensagem:\n\n\"${message.text}\""
                else -> "Responda sobre esta mensagem:\n\n\"${message.text}\""
            }
            aiRepo.streamTransformText(prompt) { partial ->
                _aiAssistantDialogText.value = partial
            }.onFailure { err ->
                _aiAssistantDialogText.value = null
                _chatNotice.value = err.localizedMessage ?: "Erro na Mensagem AI."
            }
            _isAiBusy.value = false
        }
    }

    fun rewriteDraftWithAi(draft: String, mode: String, onResult: (String) -> Unit) {
        if (draft.isBlank()) return
        viewModelScope.launch {
            _isAiBusy.value = true
            val instruction = when (mode) {
                "correct" -> "Corrija ortografia, pontuação e clareza desta mensagem mantendo o mesmo significado. Retorne apenas o texto corrigido:\n\n$draft"
                "formal" -> "Reescreva esta mensagem em tom profissional e educado em português brasileiro. Retorne apenas o texto final:\n\n$draft"
                "casual" -> "Reescreva esta mensagem em tom leve, amigável e descontraído em português brasileiro. Retorne apenas o texto final:\n\n$draft"
                else -> "Melhore a redação desta mensagem:\n\n$draft"
            }
            aiRepo.streamTransformText(instruction) { _ -> }
                .onSuccess { result -> onResult(result.trim()) }
                .onFailure { err -> _chatNotice.value = err.localizedMessage ?: "Erro ao reescrever texto." }
            _isAiBusy.value = false
        }
    }

    fun updateGroupSettings(
        title: String,
        description: String,
        allowMemberMessages: Boolean,
        allowMemberInvites: Boolean,
        participantUids: List<String>,
        participantNames: Map<String, String>,
        adminUids: List<String>
    ) {
        viewModelScope.launch {
            messagingRepo.updateGroupSettings(
                conversationId, title, description,
                allowMemberMessages, allowMemberInvites,
                participantUids, participantNames, adminUids
            ).onSuccess {
                _chatNotice.value = "Configurações do grupo atualizadas."
            }.onFailure {
                _chatNotice.value = it.localizedMessage ?: "Erro ao atualizar grupo."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }

    private companion object {
        const val TAG = "ChatViewModel"
    }
}
