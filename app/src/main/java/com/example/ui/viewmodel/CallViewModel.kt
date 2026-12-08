package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.CallSession
import com.example.data.model.IceCandidateDoc
import com.example.data.repository.CallSignalingRepository
import com.example.media.WebRtcMediaController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CallViewModel(
    private val currentUserId: String,
    private val callId: String,
    private val callRepo: CallSignalingRepository,
    private val webRtcController: WebRtcMediaController
) : ViewModel() {

    val callSession: StateFlow<CallSession?> = callRepo.observeCall(callId, currentUserId)
        .catch { err -> unwrapFirestoreError(err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val iceCandidates: StateFlow<List<IceCandidateDoc>> = callRepo.observeIceCandidates(callId, currentUserId)
        .catch { err -> unwrapFirestoreError(err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _isCameraOn = MutableStateFlow(true)
    val isCameraOn: StateFlow<Boolean> = _isCameraOn.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            callSession.collect { session ->
                if (session != null) {
                    val isVideo = session.callType == "video"
                    if (session.status == "connected" && timerJob == null) {
                        _isSpeakerOn.value = isVideo
                        webRtcController.configureAudioForCall(isVideo, _isMuted.value)
                        timerJob = launch {
                            while (isActive) {
                                delay(1000L)
                                _elapsedSeconds.value += 1L
                            }
                        }
                    } else if (session.status in listOf("ended", "declined", "missed")) {
                        timerJob?.cancel()
                        timerJob = null
                        webRtcController.restoreAudioDefaults()
                    }
                }
            }
        }
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        webRtcController.configureAudioForCall(_isSpeakerOn.value, next)
    }

    fun toggleSpeaker() {
        val next = !_isSpeakerOn.value
        _isSpeakerOn.value = next
        webRtcController.configureAudioForCall(next, _isMuted.value)
    }

    fun toggleCamera() {
        _isCameraOn.value = !_isCameraOn.value
    }

    fun switchCameraFacing() {
        _useFrontCamera.value = !_useFrontCamera.value
    }

    fun acceptCall() {
        val session = callSession.value ?: return
        viewModelScope.launch {
            val answer = webRtcController.buildLocalSdpAnswer(session.callType == "video")
            callRepo.answerCall(callId, answer)
        }
    }

    fun endCall() {
        viewModelScope.launch {
            timerJob?.cancel()
            webRtcController.restoreAudioDefaults()
            callRepo.endCall(callId, "ended", _elapsedSeconds.value)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        webRtcController.restoreAudioDefaults()
    }
}
