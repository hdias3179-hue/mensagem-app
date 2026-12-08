package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class RecordedAudioResult(
    val base64: String,
    val durationMs: Long,
    val waveform: List<Long>,
    val sizeBytes: Long
)

data class AudioPlaybackState(
    val playingMessageId: String? = null,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f
)

class AudioVoiceManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var recordStartMs: Long = 0L
    private var amplitudeJob: Job? = null
    private val sampledWaveform = mutableListOf<Long>()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _liveAmplitudes = MutableStateFlow<List<Long>>(emptyList())
    val liveAmplitudes: StateFlow<List<Long>> = _liveAmplitudes.asStateFlow()

    private var player: MediaPlayer? = null
    private var progressJob: Job? = null
    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    fun startRecording(): Result<Unit> {
        return try {
            stopPlayback()
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(32_000)
                setAudioSamplingRate(16_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            outputFile = file
            recordStartMs = System.currentTimeMillis()
            sampledWaveform.clear()
            _isRecording.value = true
            _recordingDurationMs.value = 0L
            _liveAmplitudes.value = emptyList()

            amplitudeJob?.cancel()
            amplitudeJob = scope.launch(Dispatchers.Main) {
                while (isActive && _isRecording.value) {
                    _recordingDurationMs.value = System.currentTimeMillis() - recordStartMs
                    val amp = try {
                        ((recorder?.maxAmplitude ?: 0) / 32767f * 100f).toLong().coerceIn(8L, 100L)
                    } catch (_: Exception) {
                        20L
                    }
                    sampledWaveform.add(amp)
                    _liveAmplitudes.value = sampledWaveform.takeLast(28)
                    delay(120L)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AudioVoiceManager", "Failed to start recording", e)
            cleanupRecorder()
            Result.failure(e)
        }
    }

    fun stopRecording(): Result<RecordedAudioResult> {
        return try {
            amplitudeJob?.cancel()
            recorder?.stop()
            recorder?.release()
            recorder = null
            _isRecording.value = false

            val duration = (System.currentTimeMillis() - recordStartMs).coerceAtLeast(500L)
            val file = outputFile
                ?: return Result.failure(IllegalStateException("Arquivo de áudio ausente."))
            val bytes = file.readBytes()
            file.delete()
            outputFile = null

            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (base64.length > 680_000) {
                return Result.failure(IllegalArgumentException("Áudio muito longo para envio direto (limite ~680 KB)."))
            }

            val normalizedWave = if (sampledWaveform.isEmpty()) {
                List(24) { 35L }
            } else {
                downsampleWaveform(sampledWaveform, 28)
            }
            Result.success(
                RecordedAudioResult(
                    base64 = base64,
                    durationMs = duration,
                    waveform = normalizedWave,
                    sizeBytes = bytes.size.toLong()
                )
            )
        } catch (e: Exception) {
            Log.e("AudioVoiceManager", "Failed to stop recording", e)
            cleanupRecorder()
            Result.failure(e)
        }
    }

    fun cancelRecording() {
        cleanupRecorder()
    }

    private fun cleanupRecorder() {
        amplitudeJob?.cancel()
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
        _isRecording.value = false
        _recordingDurationMs.value = 0L
        _liveAmplitudes.value = emptyList()
    }

    fun togglePlayPause(messageId: String, base64Audio: String?) {
        if (base64Audio.isNullOrBlank()) return
        val current = _playbackState.value
        if (current.playingMessageId == messageId && player != null) {
            if (current.isPlaying) {
                player?.pause()
                _playbackState.value = current.copy(isPlaying = false)
            } else {
                player?.start()
                applySpeed(current.speed)
                _playbackState.value = current.copy(isPlaying = true)
            }
            return
        }

        stopPlayback()
        try {
            val bytes = Base64.decode(base64Audio, Base64.DEFAULT)
            val tempFile = File(context.cacheDir, "play_$messageId.m4a")
            tempFile.writeBytes(bytes)

            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                    tempFile.delete()
                }
                start()
            }
            player = mp
            val dur = mp.duration.toLong().coerceAtLeast(1L)
            val speed = _playbackState.value.speed
            applySpeed(speed)
            _playbackState.value = AudioPlaybackState(
                playingMessageId = messageId,
                isPlaying = true,
                progress = 0f,
                currentPositionMs = 0L,
                durationMs = dur,
                speed = speed
            )
            progressJob?.cancel()
            progressJob = scope.launch(Dispatchers.Main) {
                while (isActive && player != null) {
                    val activePlayer = player ?: break
                    val pos = try { activePlayer.currentPosition.toLong() } catch (_: Exception) { 0L }
                    val total = try { activePlayer.duration.toLong().coerceAtLeast(1L) } catch (_: Exception) { dur }
                    _playbackState.value = _playbackState.value.copy(
                        currentPositionMs = pos,
                        durationMs = total,
                        progress = (pos.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    )
                    delay(80L)
                }
            }
        } catch (e: Exception) {
            Log.e("AudioVoiceManager", "Failed to play audio", e)
            stopPlayback()
        }
    }

    fun cyclePlaybackSpeed() {
        val nextSpeed = when (_playbackState.value.speed) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        _playbackState.value = _playbackState.value.copy(speed = nextSpeed)
        applySpeed(nextSpeed)
    }

    private fun applySpeed(speed: Float) {
        try {
            player?.let { mp ->
                if (mp.isPlaying) {
                    mp.playbackParams = PlaybackParams().setSpeed(speed)
                }
            }
        } catch (e: Exception) {
            Log.w("AudioVoiceManager", "PlaybackParams speed unsupported: ${e.message}")
        }
    }

    fun stopPlayback() {
        progressJob?.cancel()
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        _playbackState.value = AudioPlaybackState(speed = _playbackState.value.speed)
    }

    fun release() {
        cleanupRecorder()
        stopPlayback()
    }

    private fun downsampleWaveform(samples: List<Long>, targetCount: Int): List<Long> {
        if (samples.size <= targetCount) return samples
        val step = samples.size.toFloat() / targetCount
        return List(targetCount) { idx ->
            val sourceIdx = (idx * step).toInt().coerceIn(0, samples.lastIndex)
            samples[sourceIdx]
        }
    }
}
