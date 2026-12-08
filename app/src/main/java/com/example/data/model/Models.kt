package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val bio: String = "",
    val statusText: String = "Disponível no Mensagem",
    val avatarBase64: String? = null,
    val online: Boolean = true,
    val lastSeenText: String = "Online agora",
    val privacyPhoto: String = "everyone",
    val privacyStatus: String = "everyone",
    val privacyLastSeen: String = "everyone",
    val themePreset: String = "dark_cyan",
    val accentColorHex: String = "#16B8F4",
    val wallpaperId: String = "network_glow",
    val textScale: Double = 1.0,
    val notificationSound: String = "Ciano Cristal",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateUserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val pinLockEnabled: Boolean = false,
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val blockedUids: List<String> = emptyList(),
    val connectedDevices: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectoryUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val bio: String = "",
    val statusText: String = "",
    val avatarBase64: String? = null,
    val online: Boolean = false,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactUid: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarBase64: String? = null,
    val favorite: Boolean = false,
    val blocked: Boolean = false,
    val customSound: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val type: String = "direct",
    val title: String = "",
    val description: String = "",
    val avatarBase64: String? = null,
    val participantNames: Map<String, String> = emptyMap(),
    val adminUids: List<String> = emptyList(),
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageType: String = "text",
    val lastMessageStatus: String = "sent",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val pinnedByUids: List<String> = emptyList(),
    val favoriteByUids: List<String> = emptyList(),
    val unreadCounts: Map<String, Long> = emptyMap(),
    val allowMemberMessages: Boolean = true,
    val allowMemberInvites: Boolean = true,
    val communityGroupIds: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val mediaName: String? = null,
    val mediaMimeType: String? = null,
    val mediaSizeBytes: Long = 0L,
    val mediaBase64: String? = null,
    val audioDurationMs: Long = 0L,
    val waveform: List<Long> = emptyList(),
    val transcription: String? = null,
    val replyToMessageId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val forwardedFrom: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val deliveredToUids: List<String> = emptyList(),
    val readByUids: List<String> = emptyList(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val pinned: Boolean = false,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorAvatarBase64: String? = null,
    val visibleToUids: List<String> = emptyList(),
    val contentType: String = "text",
    val text: String = "",
    val emoji: String = "",
    val bgColorHex: String = "#0A2540",
    val mediaBase64: String? = null,
    val viewerUids: List<String> = emptyList(),
    val reactions: Map<String, String> = emptyMap(),
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "audio",
    val status: String = "ringing",
    val sdpOffer: String = "",
    val sdpAnswer: String = "",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IceCandidateDoc(
    @DocumentId val id: String = "",
    val callId: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val sdpMid: String = "0",
    val sdpMLineIndex: Long = 0L,
    val candidate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val actionType: String = "chat",
    @ServerTimestamp val createdAt: Timestamp? = null
)
