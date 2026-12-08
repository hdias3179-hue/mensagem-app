package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.StatusPost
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
import java.util.Date

class StatusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeVisibleStatuses(userId: String): Flow<List<StatusPost>> = flow {
        val path = "statuses"
        emitAll(
            db.collection("statuses")
                .whereArrayContains("visibleToUids", userId)
                .snapshots()
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    snap.toObjects(StatusPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { post ->
                            val exp = post.expiresAt?.toDate()?.time ?: Long.MAX_VALUE
                            exp > nowMs
                        }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun publishStatus(
        authorName: String,
        authorAvatarBase64: String?,
        contactUids: List<String>,
        contentType: String,
        text: String,
        emoji: String,
        bgColorHex: String,
        mediaBase64: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            val visible = (contactUids + uid).distinct().take(100)
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
            val docRef = db.collection("statuses").document()
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to authorName.ifBlank { "Usuário" }.take(80),
                "authorAvatarBase64" to authorAvatarBase64?.takeIf { it.length <= 300_000 },
                "visibleToUids" to visible,
                "contentType" to contentType,
                "text" to text.trim().take(500),
                "emoji" to emoji.take(20),
                "bgColorHex" to bgColorHex.take(9),
                "mediaBase64" to mediaBase64?.takeIf { it.length <= 700_000 },
                "viewerUids" to listOf(uid),
                "reactions" to emptyMap<String, String>(),
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "statuses")
            Result.failure(e)
        }
    }

    suspend fun markViewedAndReact(status: StatusPost, emoji: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val updates = mutableMapOf<String, Any>(
                "viewerUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (emoji != null) {
                val updatedReactions = status.reactions.toMutableMap().apply { put(uid, emoji) }
                updates["reactions"] = updatedReactions
            }
            db.collection("statuses").document(status.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "statuses/${status.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        return try {
            db.collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "statuses/$statusId")
            Result.failure(e)
        }
    }
}
