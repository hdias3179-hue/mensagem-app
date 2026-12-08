package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Conversation> { userId in it.pinnedByUids }
                                .thenByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeConversation(conversationId: String, userId: String): Flow<Conversation?> = flow {
        val path = "conversations/$conversationId"
        emitAll(
            db.collection("conversations").document(conversationId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getOrCreateDirectConversation(
        myUid: String,
        myName: String,
        peerUid: String,
        peerName: String,
        peerAvatar: String?
    ): Result<String> {
        return try {
            requireUserId()
            val sorted = listOf(myUid, peerUid).sorted()
            val docId = "dm_${sorted[0].take(20)}_${sorted[1].take(20)}"
            val ref = db.collection("conversations").document(docId)
            val existing = try {
                ref.get().await()
            } catch (_: Exception) {
                null
            }
            if (existing != null && existing.exists()) {
                return Result.success(docId)
            }
            val payload = mutableMapOf<String, Any?>(
                "participantUids" to sorted,
                "type" to "direct",
                "title" to peerName.take(100),
                "description" to "Conversa direta protegida no Mensagem",
                "avatarBase64" to peerAvatar?.takeIf { it.length <= 300_000 },
                "participantNames" to mapOf(myUid to myName.take(80), peerUid to peerName.take(80)),
                "adminUids" to sorted,
                "lastMessageText" to "Conversa iniciada",
                "lastMessageSenderId" to myUid,
                "lastMessageType" to "text",
                "lastMessageStatus" to "sent",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "pinnedByUids" to emptyList<String>(),
                "favoriteByUids" to emptyList<String>(),
                "unreadCounts" to mapOf(myUid to 0L, peerUid to 0L),
                "allowMemberMessages" to true,
                "allowMemberInvites" to false,
                "communityGroupIds" to emptyList<String>(),
                "followerCount" to 2L,
                "createdBy" to myUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun createRoom(
        type: String,
        title: String,
        description: String,
        participantUids: List<String>,
        participantNames: Map<String, String>,
        allowMemberMessages: Boolean = true,
        allowMemberInvites: Boolean = true
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Informe um nome válido."))
        val allParticipants = (participantUids + uid).distinct().take(50)
        return try {
            val docRef = db.collection("conversations").document()
            val unreadMap = allParticipants.associateWith { 0L }
            val payload = mapOf(
                "participantUids" to allParticipants,
                "type" to type,
                "title" to cleanTitle,
                "description" to description.trim().take(400),
                "participantNames" to participantNames,
                "adminUids" to listOf(uid),
                "lastMessageText" to when (type) {
                    "channel" -> "Canal criado"
                    "community" -> "Comunidade criada"
                    else -> "Grupo criado"
                },
                "lastMessageSenderId" to uid,
                "lastMessageType" to "text",
                "lastMessageStatus" to "sent",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "pinnedByUids" to emptyList<String>(),
                "favoriteByUids" to emptyList<String>(),
                "unreadCounts" to unreadMap,
                "allowMemberMessages" to allowMemberMessages,
                "allowMemberInvites" to allowMemberInvites,
                "communityGroupIds" to emptyList<String>(),
                "followerCount" to allParticipants.size.toLong(),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        messageType: String = "text",
        mediaName: String? = null,
        mediaMimeType: String? = null,
        mediaSizeBytes: Long = 0L,
        mediaBase64: String? = null,
        audioDurationMs: Long = 0L,
        waveform: List<Long> = emptyList(),
        transcription: String? = null,
        replyTo: ChatMessage? = null,
        forwardedFrom: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val convId = conversation.id
        if (convId.isBlank()) return Result.failure(IllegalArgumentException("Conversa inválida."))
        val safeText = text.trim().take(4000)

        return try {
            val msgRef = db.collection("conversations").document(convId)
                .collection("messages").document()
            val msgPayload = mutableMapOf<String, Any?>(
                "conversationId" to convId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Usuário" }.take(80),
                "participantUids" to conversation.participantUids.take(50),
                "text" to safeText,
                "messageType" to messageType,
                "mediaName" to mediaName?.take(200),
                "mediaMimeType" to mediaMimeType?.take(100),
                "mediaSizeBytes" to mediaSizeBytes.coerceAtLeast(0L),
                "mediaBase64" to mediaBase64?.takeIf { it.length <= 700_000 },
                "audioDurationMs" to audioDurationMs.coerceAtLeast(0L),
                "waveform" to waveform.take(80).takeIf { it.isNotEmpty() },
                "transcription" to transcription?.take(2000),
                "replyToMessageId" to replyTo?.id,
                "replyToText" to replyTo?.text?.take(300),
                "replyToSenderName" to replyTo?.senderName?.take(80),
                "forwardedFrom" to forwardedFrom?.take(80),
                "reactions" to emptyMap<String, String>(),
                "deliveredToUids" to listOf(uid),
                "readByUids" to listOf(uid),
                "edited" to false,
                "deleted" to false,
                "pinned" to false,
                "pollQuestion" to pollQuestion?.take(250),
                "pollOptions" to pollOptions.take(10).takeIf { it.isNotEmpty() },
                "pollVotes" to if (pollOptions.isNotEmpty()) emptyMap<String, Long>() else null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val previewText = when (messageType) {
                "image" -> "📷 Foto${if (safeText.isNotBlank()) ": $safeText" else ""}"
                "video" -> "🎥 Vídeo${if (safeText.isNotBlank()) ": $safeText" else ""}"
                "document" -> "📄 ${mediaName ?: "Documento"}"
                "audio" -> "🎤 Mensagem de voz (${(audioDurationMs / 1000).coerceAtLeast(1)}s)"
                "location" -> "📍 Localização compartilhada"
                "contact" -> "👤 Contato: $safeText"
                "poll" -> "📊 Enquete: ${pollQuestion ?: safeText}"
                else -> safeText
            }.take(500)

            val updatedUnread = conversation.unreadCounts.toMutableMap()
            conversation.participantUids.forEach { participant ->
                if (participant == uid) {
                    updatedUnread[participant] = 0L
                } else {
                    updatedUnread[participant] = (updatedUnread[participant] ?: 0L) + 1L
                }
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                db.collection("conversations").document(convId),
                mapOf(
                    "lastMessageText" to previewText,
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to messageType,
                    "lastMessageStatus" to "sent",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to updatedUnread,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId/messages")
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation, messages: List<ChatMessage>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val convId = conversation.id
        if (convId.isBlank()) return Result.success(Unit)
        return try {
            val unreadMessages = messages.filter { it.senderId != uid && uid !in it.readByUids }.takeLast(15)
            val needsConvUnreadReset = (conversation.unreadCounts[uid] ?: 0L) > 0L ||
                (conversation.lastMessageSenderId != uid && conversation.lastMessageStatus != "read")

            if (unreadMessages.isEmpty() && !needsConvUnreadReset) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            unreadMessages.forEach { msg ->
                val ref = db.collection("conversations").document(convId)
                    .collection("messages").document(msg.id)
                batch.update(
                    ref,
                    mapOf(
                        "deliveredToUids" to FieldValue.arrayUnion(uid),
                        "readByUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (needsConvUnreadReset) {
                val updatedUnread = conversation.unreadCounts.toMutableMap().apply { put(uid, 0L) }
                val newStatus = if (conversation.lastMessageSenderId != uid) "read" else conversation.lastMessageStatus
                batch.update(
                    db.collection("conversations").document(convId),
                    mapOf(
                        "unreadCounts" to updatedUnread,
                        "lastMessageStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            val updated = message.reactions.toMutableMap()
            if (updated[uid] == emoji) {
                updated.remove(uid)
            } else {
                updated[uid] = emoji
            }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun editMessage(conversationId: String, messageId: String, newText: String): Result<Unit> {
        requireUserId()
        val clean = newText.trim().take(4000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Mensagem não pode ficar vazia."))
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to clean,
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun softDeleteMessage(conversationId: String, messageId: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to "Mensagem apagada",
                        "deleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun togglePinMessage(conversationId: String, message: ChatMessage): Result<Unit> {
        requireUserId()
        return try {
            val newPinned = !message.pinned
            val batch = db.batch()
            batch.update(
                db.collection("conversations").document(conversationId)
                    .collection("messages").document(message.id),
                mapOf("pinned" to newPinned, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("conversations").document(conversationId),
                mapOf(
                    "pinnedMessageId" to if (newPinned) message.id else "",
                    "pinnedMessageText" to if (newPinned) message.text.take(500) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun attachTranscription(conversationId: String, messageId: String, transcription: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "transcription" to transcription.take(2000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun voteInPoll(conversationId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            val votes = message.pollVotes.toMutableMap()
            votes[uid] = optionIndex.toLong()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(mapOf("pollVotes" to votes, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun togglePinConversation(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            val updated = if (uid in conversation.pinnedByUids) {
                conversation.pinnedByUids - uid
            } else {
                (conversation.pinnedByUids + uid).distinct()
            }
            db.collection("conversations").document(conversation.id)
                .update(mapOf("pinnedByUids" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteConversation(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            val updated = if (uid in conversation.favoriteByUids) {
                conversation.favoriteByUids - uid
            } else {
                (conversation.favoriteByUids + uid).distinct()
            }
            db.collection("conversations").document(conversation.id)
                .update(mapOf("favoriteByUids" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    suspend fun updateGroupSettings(
        conversationId: String,
        title: String,
        description: String,
        allowMemberMessages: Boolean,
        allowMemberInvites: Boolean,
        participantUids: List<String>,
        participantNames: Map<String, String>,
        adminUids: List<String>
    ): Result<Unit> {
        requireUserId()
        return try {
            db.collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(400),
                        "allowMemberMessages" to allowMemberMessages,
                        "allowMemberInvites" to allowMemberInvites,
                        "participantUids" to participantUids.distinct().take(50),
                        "participantNames" to participantNames,
                        "adminUids" to adminUids.distinct().take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }
}
