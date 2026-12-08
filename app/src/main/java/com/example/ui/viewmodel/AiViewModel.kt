package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.AiChatMessage
import com.example.data.model.UiState
import com.example.data.repository.MensagemAiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AiViewModel(
    private val currentUserId: String,
    private val aiRepo: MensagemAiRepository
) : ViewModel() {

    val historyState: StateFlow<UiState<List<AiChatMessage>>> = aiRepo.observeAiHistory(currentUserId)
        .map<List<AiChatMessage>, UiState<List<AiChatMessage>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "AI history error", root)
            emit(UiState.Error(root.localizedMessage ?: "Erro ao carregar histórico da IA"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearError() {
        _errorMessage.value = null
    }

    fun sendPrompt(prompt: String, actionType: String = "chat") {
        val clean = prompt.trim()
        if (clean.isEmpty() || _isGenerating.value) return

        val existingHistory = (historyState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _errorMessage.value = null
            _isGenerating.value = true
            _streamingReply.value = ""
            aiRepo.saveAiMessage(role = "user", text = clean, actionType = actionType)

            val result = aiRepo.streamChatReply(
                historyMessages = existingHistory,
                userPrompt = clean,
                onPartialText = { partial ->
                    _streamingReply.value = partial
                }
            )
            result.onSuccess { fullReply ->
                aiRepo.saveAiMessage(role = "model", text = fullReply, actionType = actionType)
                _streamingReply.value = null
            }.onFailure { err ->
                _streamingReply.value = null
                _errorMessage.value = err.localizedMessage ?: "Falha na comunicação com a Mensagem AI."
            }
            _isGenerating.value = false
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            aiRepo.clearAiHistory()
        }
    }

    private companion object {
        const val TAG = "AiViewModel"
    }
}
