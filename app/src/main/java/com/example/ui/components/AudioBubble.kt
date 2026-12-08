package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.media.AudioPlaybackState
import com.example.ui.theme.LuminousCyan

@Composable
fun AudioMessageBubbleContent(
    message: ChatMessage,
    isMine: Boolean,
    playbackState: AudioPlaybackState,
    isTranscribing: Boolean,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRequestTranscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isThisMessage = playbackState.playingMessageId == message.id
    val isPlaying = isThisMessage && playbackState.isPlaying
    val progress = if (isThisMessage) playbackState.progress else 0f
    val waveform = if (message.waveform.isNotEmpty()) {
        message.waveform
    } else {
        listOf(22L, 48L, 65L, 35L, 78L, 52L, 84L, 44L, 60L, 30L, 72L, 54L, 38L, 64L, 42L, 28L)
    }

    val barActiveColor = if (isMine) Color.White else LuminousCyan
    val barInactiveColor = if (isMine) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.25f)
    val speedLabel = when (playbackState.speed) {
        1.5f -> "1,5x"
        2.0f -> "2x"
        else -> "1x"
    }

    Column(modifier = modifier.width(236.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isMine) Color.White.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    )
                    .testTag("audio_play_${message.id}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar áudio" else "Reproduzir áudio",
                    tint = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                ) {
                    val count = waveform.size
                    val barWidth = (size.width / (count * 1.6f)).coerceAtLeast(3.dp.toPx())
                    val gap = (size.width - barWidth * count) / (count - 1).coerceAtLeast(1)
                    waveform.forEachIndexed { idx, amp ->
                        val ratio = (idx.toFloat() / count.toFloat())
                        val normalized = (amp.coerceIn(10L, 100L) / 100f)
                        val barH = (size.height * normalized).coerceAtLeast(4.dp.toPx())
                        val top = (size.height - barH) / 2f
                        val x = idx * (barWidth + gap)
                        drawRoundRect(
                            color = if (ratio <= progress && isThisMessage) barActiveColor else barInactiveColor,
                            topLeft = Offset(x, top),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val timeLabel = if (isThisMessage && playbackState.currentPositionMs > 0L) {
                        formatDurationMs(playbackState.currentPositionMs)
                    } else {
                        formatDurationMs(message.audioDurationMs)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isMine && message.readByUids.size <= 1) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(LuminousCyan)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.25f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onCycleSpeed)
                    ) {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        if (!message.transcription.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.20f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Transcrição: ${message.transcription}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isTranscribing, onClick = onRequestTranscription)
                    .padding(vertical = 3.dp, horizontal = 4.dp)
            ) {
                if (isTranscribing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.5.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Transcrevendo áudio...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isMine) Color.White else LuminousCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Transcrever para texto",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMine) Color.White else LuminousCyan
                    )
                }
            }
        }
    }
}
