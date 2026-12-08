package com.example.media

import android.content.Context
import android.media.AudioManager
import java.util.UUID

class WebRtcMediaController(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun configureAudioForCall(speakerphoneOn: Boolean, micMuted: Boolean) {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = speakerphoneOn
            audioManager?.isMicrophoneMute = micMuted
        } catch (_: Exception) {
        }
    }

    fun restoreAudioDefaults() {
        try {
            audioManager?.mode = AudioManager.MODE_NORMAL
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = false
            audioManager?.isMicrophoneMute = false
        } catch (_: Exception) {
        }
    }

    fun buildLocalSdpOffer(isVideo: Boolean): String {
        val sessionId = System.currentTimeMillis()
        val mediaAudio = "m=audio 9 UDP/TLS/RTP/SAVPF 111\nc=IN IP4 0.0.0.0\na=rtpmap:111 opus/48000/2\na=sendrecv"
        val mediaVideo = if (isVideo) {
            "\nm=video 9 UDP/TLS/RTP/SAVPF 96\nc=IN IP4 0.0.0.0\na=rtpmap:96 VP8/90000\na=sendrecv"
        } else ""
        return "v=0\no=- $sessionId 2 IN IP4 127.0.0.1\ns=MensagemWebRTC\nt=0 0\n$mediaAudio$mediaVideo"
    }

    fun buildLocalSdpAnswer(isVideo: Boolean): String {
        val sessionId = System.currentTimeMillis()
        val mediaAudio = "m=audio 9 UDP/TLS/RTP/SAVPF 111\nc=IN IP4 0.0.0.0\na=rtpmap:111 opus/48000/2\na=sendrecv"
        val mediaVideo = if (isVideo) {
            "\nm=video 9 UDP/TLS/RTP/SAVPF 96\nc=IN IP4 127.0.0.1\na=rtpmap:96 VP8/90000\na=sendrecv"
        } else ""
        return "v=0\no=- $sessionId 2 IN IP4 127.0.0.1\ns=MensagemWebRTCAnswer\nt=0 0\n$mediaAudio$mediaVideo"
    }

    fun buildSampleIceCandidate(): String {
        val ufrag = UUID.randomUUID().toString().take(8)
        return "candidate:$ufrag 1 udp 2122260223 192.168.1.10 54321 typ host generation 0"
    }
}
