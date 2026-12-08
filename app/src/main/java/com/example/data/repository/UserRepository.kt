package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ContactEntry
import com.example.data.model.DirectoryUser
import com.example.data.model.PrivateUserSettings
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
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
import java.security.MessageDigest

class UserRepository(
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

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observePrivateSettings(userId: String): Flow<PrivateUserSettings?> = flow {
        val path = "users/$userId/private/account"
        emitAll(
            db.collection("users").document(userId)
                .collection("private").document("account")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PrivateUserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeContacts(userId: String): Flow<List<ContactEntry>> = flow {
        val path = "users/$userId/contacts"
        emitAll(
            db.collection("users").document(userId)
                .collection("contacts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContactEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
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

    fun observeDirectoryUsers(): Flow<List<DirectoryUser>> = flow {
        val uid = requireUserId()
        val path = "user_directory"
        emitAll(
            db.collection("user_directory")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectoryUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrUpdateOnboardingProfile(
        displayName: String,
        rawUsername: String,
        phone: String,
        bio: String,
        avatarBase64: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val email = auth.currentUser?.email.orEmpty()
        val cleanName = displayName.trim().take(80)
        val cleanUsername = rawUsername.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9_.]"), "").take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Informe seu nome completo."))
        if (cleanUsername.length < 3) return Result.failure(IllegalArgumentException("Nome de usuário deve ter ao menos 3 caracteres."))

        return try {
            val profileRef = db.collection("users").document(uid)
            val existing = profileRef.get().await()
            val cleanBio = bio.trim().take(250)

            if (!existing.exists()) {
                val profileData = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "usernameLower" to cleanUsername.lowercase(),
                    "bio" to cleanBio,
                    "statusText" to "Disponível no Mensagem",
                    "avatarBase64" to avatarBase64?.takeIf { it.length <= 300_000 },
                    "online" to true,
                    "lastSeenText" to "Online agora",
                    "privacyPhoto" to "everyone",
                    "privacyStatus" to "everyone",
                    "privacyLastSeen" to "everyone",
                    "themePreset" to "dark_cyan",
                    "accentColorHex" to "#16B8F4",
                    "wallpaperId" to "network_glow",
                    "textScale" to 1.0,
                    "notificationSound" to "Ciano Cristal",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                profileRef.set(profileData).await()
            } else {
                val updateData = mutableMapOf<String, Any?>(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "usernameLower" to cleanUsername.lowercase(),
                    "bio" to cleanBio,
                    "avatarBase64" to avatarBase64?.takeIf { it.length <= 300_000 },
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                profileRef.update(updateData).await()
            }

            // Sync public directory (zero PII)
            val dirRef = db.collection("user_directory").document(uid)
            val dirExisting = dirRef.get().await()
            if (!dirExisting.exists()) {
                val dirMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "usernameLower" to cleanUsername.lowercase(),
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "statusText" to "Disponível no Mensagem",
                    "avatarBase64" to avatarBase64?.takeIf { it.length <= 300_000 },
                    "online" to true,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                dirRef.set(dirMap).await()
            } else {
                val dirUpdate = mutableMapOf<String, Any?>(
                    "username" to cleanUsername,
                    "usernameLower" to cleanUsername.lowercase(),
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "avatarBase64" to avatarBase64?.takeIf { it.length <= 300_000 },
                    "online" to true,
                    "discoverable" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                dirRef.update(dirUpdate).await()
            }

            // Sync private PII settings
            val privRef = db.collection("users").document(uid).collection("private").document("account")
            val privExisting = privRef.get().await()
            val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".take(50)
            if (!privExisting.exists()) {
                privRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(120),
                        "phone" to phone.trim().take(30),
                        "pinLockEnabled" to false,
                        "pinHash" to "",
                        "biometricEnabled" to false,
                        "blockedUids" to emptyList<String>(),
                        "connectedDevices" to listOf(deviceLabel),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                privRef.update(
                    mapOf(
                        "email" to email.take(120),
                        "phone" to phone.trim().take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        displayName: String,
        username: String,
        bio: String,
        statusText: String,
        avatarBase64: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanName = displayName.trim().take(80)
        val cleanUsername = username.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9_.]"), "").take(30)
        if (cleanName.isEmpty() || cleanUsername.length < 3) {
            return Result.failure(IllegalArgumentException("Nome e @usuário válidos são obrigatórios."))
        }
        return try {
            val updates = mutableMapOf<String, Any?>(
                "displayName" to cleanName,
                "username" to cleanUsername,
                "usernameLower" to cleanUsername.lowercase(),
                "bio" to bio.trim().take(250),
                "statusText" to statusText.trim().take(120),
                "avatarBase64" to avatarBase64?.takeIf { it.length <= 300_000 },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("users").document(uid).update(updates).await()

            val dirUpdates = mutableMapOf<String, Any?>(
                "displayName" to cleanName,
                "username" to cleanUsername,
                "usernameLower" to cleanUsername.lowercase(),
                "bio" to bio.trim().take(250),
                "statusText" to statusText.trim().take(120),
                "avatarBase64" to avatarBase64?.takeIf { it.length <= 300_000 },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("user_directory").document(uid).update(dirUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePrivacyPreferences(
        privacyPhoto: String,
        privacyStatus: String,
        privacyLastSeen: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "privacyPhoto" to privacyPhoto,
                    "privacyStatus" to privacyStatus,
                    "privacyLastSeen" to privacyLastSeen,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateAppearancePreferences(
        themePreset: String,
        accentColorHex: String,
        wallpaperId: String,
        textScale: Float,
        notificationSound: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "themePreset" to themePreset,
                    "accentColorHex" to accentColorHex,
                    "wallpaperId" to wallpaperId,
                    "textScale" to textScale.toDouble(),
                    "notificationSound" to notificationSound.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateSecuritySettings(
        pinEnabled: Boolean,
        pinCode: String,
        biometricEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            val hash = if (pinCode.isNotEmpty()) sha256(pinCode) else ""
            db.collection("users").document(uid)
                .collection("private").document("account")
                .update(
                    mapOf(
                        "pinLockEnabled" to pinEnabled,
                        "pinHash" to hash,
                        "biometricEnabled" to biometricEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/private/account")
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val text = if (online) "Online agora" else "Visto recentemente"
            db.collection("users").document(uid).update(
                mapOf(
                    "online" to online,
                    "lastSeenText" to text,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("user_directory").document(uid).update(
                mapOf(
                    "online" to online,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun addContact(directoryUser: DirectoryUser): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val contactId = directoryUser.userId
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "contactUid" to contactId,
                "displayName" to directoryUser.displayName.take(80),
                "username" to directoryUser.username.take(30),
                "bio" to directoryUser.bio.take(250),
                "avatarBase64" to directoryUser.avatarBase64?.takeIf { it.length <= 300_000 },
                "favorite" to false,
                "blocked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("users").document(uid)
                .collection("contacts").document(contactId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/contacts/$contactId")
            Result.failure(e)
        }
    }

    suspend fun toggleBlockContact(contactId: String, blocked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            db.collection("users").document(uid)
                .collection("contacts").document(contactId)
                .update(mapOf("blocked" to blocked, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            val privRef = db.collection("users").document(uid).collection("private").document("account")
            if (blocked) {
                privRef.update(
                    mapOf(
                        "blockedUids" to FieldValue.arrayUnion(contactId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                privRef.update(
                    mapOf(
                        "blockedUids" to FieldValue.arrayRemove(contactId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/contacts/$contactId")
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteContact(contactId: String, favorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            db.collection("users").document(uid)
                .collection("contacts").document(contactId)
                .update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/contacts/$contactId")
            Result.failure(e)
        }
    }

    suspend fun removeContact(contactId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        return try {
            db.collection("users").document(uid)
                .collection("contacts").document(contactId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/contacts/$contactId")
            Result.failure(e)
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
