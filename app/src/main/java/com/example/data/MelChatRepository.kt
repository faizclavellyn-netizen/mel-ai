package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MelChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun publicProfilesCol() = db.collection("publicProfiles")
    private fun followsCol() = db.collection("follows")
    private fun dmThreadsCol() = db.collection("dmThreads")
    private fun blockedCol(uid: String) = db.collection("users").document(uid).collection("blockedUsers")
    private fun notificationsCol(uid: String) = db.collection("users").document(uid).collection("notifications")
    private fun ownerBroadcastsCol() = db.collection("ownerBroadcasts")
    private fun reportsCol() = db.collection("reports")

    suspend fun syncMyPublicProfile(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        avatarData: String? = null,
        bannerData: String? = null,
        isDev: Boolean
    ): Result<Unit> {
        val path = "publicProfiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = displayName.trim().ifBlank { "Pengguna Mel" }.take(120)
            val safeUsername = normalizeUsername(username).take(32)
            val safeBio = bio.trim().take(200)
            val safePhoto = photoUrl?.trim()?.takeIf { it.startsWith("https://") }?.take(500).orEmpty()
            val safeAvatarData = avatarData?.takeIf { it.length <= 80_000 }
            val safeBannerData = bannerData?.takeIf { it.length <= 200_000 }
            val ref = publicProfilesCol().document(uid)
            val existingSnap = runCatching { ref.get().await() }.getOrNull()
            val hasJoinedAt = existingSnap?.getTimestamp("joinedAt") != null
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", safeName)
                put("username", safeUsername)
                put("bio", safeBio)
                if (safePhoto.isNotEmpty()) put("photoUrl", safePhoto)
                if (safeAvatarData != null) put("avatarData", safeAvatarData)
                if (safeBannerData != null) put("bannerData", safeBannerData)
                if (!hasJoinedAt) put("joinedAt", FieldValue.serverTimestamp())
                put("isDev", isDev && isDevAccountEmail(auth.currentUser?.email, auth.currentUser?.isEmailVerified == true))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyNote(
        userId: String,
        noteText: String,
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        avatarData: String? = null,
        isDev: Boolean
    ): Result<Unit> {
        val path = "publicProfiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = displayName.trim().ifBlank { "Pengguna Mel" }.take(120)
            val safeUsername = normalizeUsername(username).take(32)
            val safeBio = bio.trim().take(200)
            val safeNote = noteText.trim().take(80)
            val safePhoto = photoUrl?.trim()?.takeIf { it.startsWith("https://") }?.take(500).orEmpty()
            val safeAvatarData = avatarData?.takeIf { it.length <= 80_000 }
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", safeName)
                put("username", safeUsername)
                put("bio", safeBio)
                if (safePhoto.isNotEmpty()) put("photoUrl", safePhoto)
                if (!safeAvatarData.isNullOrEmpty()) put("avatarData", safeAvatarData)
                put("noteText", safeNote)
                put("isDev", isDev && isDevAccountEmail(auth.currentUser?.email, auth.currentUser?.isEmailVerified == true))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            publicProfilesCol().document(uid).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublicProfiles(): Flow<List<PublicProfileDoc>> = flow {
        emitAll(
            publicProfilesCol()
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val parsed = doc.toObject(
                            PublicProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val rawIsDev = doc.getBoolean("isDev") ?: false
                        val rawIsOnline = doc.getBoolean("isOnline") ?: false
                        parsed.copy(
                            isDev = rawIsDev || parsed.isDev,
                            isOnline = rawIsOnline
                        )
                    }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "publicProfiles")
                    emit(emptyList())
                }
        )
    }

    suspend fun updateMyPresence(
        userId: String,
        isOnline: Boolean
    ): Result<Unit> {
        val path = "publicProfiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = publicProfilesCol().document(uid)
            val existingSnap = runCatching { ref.get().await() }.getOrNull()
            if (existingSnap == null || !existingSnap.exists()) {
                return Result.success(Unit)
            }
            ref.set(
                mapOf(
                    "isOnline" to isOnline,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyFollowing(userId: String): Flow<List<FollowDoc>> = flow {
        emitAll(
            followsCol()
                .whereEqualTo("followerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FollowDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "follows")
                    emit(emptyList())
                }
        )
    }

    fun observeMyFollowers(userId: String): Flow<List<FollowDoc>> = flow {
        emitAll(
            followsCol()
                .whereEqualTo("targetId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FollowDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "follows")
                    emit(emptyList())
                }
        )
    }

    suspend fun followUser(myUid: String, targetUid: String): Result<Unit> {
        val docId = followDocIdFor(myUid, targetUid)
        return try {
            val uid = requireUserId()
            check(uid == myUid && targetUid.isNotBlank() && targetUid != uid)
            followsCol().document(docId).set(
                mapOf(
                    "followerId" to uid,
                    "targetId" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "follows/$docId")
            Result.failure(e)
        }
    }

    suspend fun unfollowUser(myUid: String, targetUid: String): Result<Unit> {
        val docId = followDocIdFor(myUid, targetUid)
        return try {
            val uid = requireUserId()
            check(uid == myUid)
            followsCol().document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "follows/$docId")
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(userId: String): Flow<Set<String>> = flow {
        emitAll(
            blockedCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { it.getString("blockedUid") ?: it.id }.toSet()
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/blockedUsers")
                    emit(emptySet())
                }
        )
    }

    suspend fun blockUser(myUid: String, targetUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == myUid && targetUid.isNotBlank() && targetUid != uid)
            blockedCol(uid).document(targetUid).set(
                mapOf(
                    "blockedUid" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Also unfollow when blocking
            runCatching { followsCol().document(followDocIdFor(uid, targetUid)).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$myUid/blockedUsers/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(myUid: String, targetUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == myUid)
            blockedCol(uid).document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$myUid/blockedUsers/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun reportUser(
        myUid: String,
        targetUid: String,
        reason: String,
        threadId: String? = null
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == myUid && targetUid.isNotBlank() && targetUid != uid)
            val safeReason = reason.trim().take(300)
            if (safeReason.length < 3) {
                return Result.failure(IllegalArgumentException("Alasan laporan minimal 3 karakter."))
            }
            val payload = buildMap<String, Any> {
                put("reporterId", uid)
                put("targetUid", targetUid)
                put("reason", safeReason)
                if (!threadId.isNullOrBlank()) put("threadId", threadId.take(260))
                put("createdAt", FieldValue.serverTimestamp())
            }
            reportsCol().document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    // Query with whereArrayContains only (no composite index needed) and sort client-side.
    fun observeDmThreads(userId: String): Flow<List<DmThreadDoc>> = flow {
        emitAll(
            dmThreadsCol()
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DmThreadDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "dmThreads")
                    emit(emptyList())
                }
        )
    }

    // Query with whereArrayContains only (no composite index needed) and sort client-side by seq.
    fun observeDmMessages(threadId: String, userId: String): Flow<List<DmMessageDoc>> = flow {
        emitAll(
            dmThreadsCol()
                .document(threadId)
                .collection("messages")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DmMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.seq }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "dmThreads/$threadId/messages")
                    emit(emptyList())
                }
        )
    }

    suspend fun sendDmText(
        myUid: String,
        peerUid: String,
        rawText: String
    ): Result<Unit> {
        val text = rawText.trim().take(4000)
        if (text.isEmpty()) return Result.success(Unit)
        return sendDmInternal(
            myUid = myUid,
            peerUid = peerUid,
            text = text,
            messageType = "text",
            previewText = text.replace("\n", " ").take(180),
            skill = null
        )
    }

    suspend fun sendSharedSkill(
        myUid: String,
        peerUid: String,
        skill: AgentSkillDoc
    ): Result<Unit> {
        val intro = "Membagikan keahlian @${skill.slug}: ${skill.title}".take(240)
        return sendDmInternal(
            myUid = myUid,
            peerUid = peerUid,
            text = intro,
            messageType = "skill",
            previewText = "Keahlian @${skill.slug}".take(180),
            skill = skill
        )
    }

    suspend fun sendDmMedia(
        myUid: String,
        peerUid: String,
        media: ProfileMediaStore.PreparedDmMedia,
        caption: String = ""
    ): Result<Unit> {
        val safeCaption = caption.trim().take(4000)
        val isVideo = media.messageType == "video"
        val previewPrefix = if (isVideo) "🎥 Video" else "📷 Foto"
        val preview = if (safeCaption.isNotEmpty()) "$previewPrefix · $safeCaption" else previewPrefix
        return sendDmInternal(
            myUid = myUid,
            peerUid = peerUid,
            text = safeCaption,
            messageType = media.messageType,
            previewText = preview.replace("\n", " ").take(180),
            skill = null,
            media = media
        )
    }

    suspend fun markThreadRead(
        threadId: String,
        myUid: String,
        participantIds: List<String>,
        latestSeq: Long
    ): Result<Unit> {
        if (threadId.isBlank() || participantIds.size != 2 || latestSeq <= 0L) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            check(uid == myUid && uid in participantIds)
            val field = if (participantIds[0] == uid) "readSeqA" else "readSeqB"
            dmThreadsCol().document(threadId).update(field, latestSeq).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun updateTypingStatus(
        threadId: String,
        myUid: String,
        participantIds: List<String>,
        isTyping: Boolean
    ): Result<Unit> {
        if (threadId.isBlank() || participantIds.size != 2) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            check(uid == myUid && uid in participantIds)
            val field = if (participantIds[0] == uid) "typingAtA" else "typingAtB"
            val value = if (isTyping) System.currentTimeMillis() else 0L
            dmThreadsCol().document(threadId).update(field, value).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    private suspend fun sendDmInternal(
        myUid: String,
        peerUid: String,
        text: String,
        messageType: String,
        previewText: String,
        skill: AgentSkillDoc?,
        media: ProfileMediaStore.PreparedDmMedia? = null
    ): Result<Unit> {
        val threadId = dmThreadIdFor(myUid, peerUid)
        return try {
            val uid = requireUserId()
            check(uid == myUid && peerUid.isNotBlank() && peerUid != uid)
            val pair = dmParticipantsFor(uid, peerUid)
            val isSlotA = pair[0] == uid
            val threadRef = dmThreadsCol().document(threadId)
            val msgRef = threadRef.collection("messages").document()
            val seq = System.currentTimeMillis()

            val msgPayload = buildMap<String, Any> {
                put("senderId", uid)
                put("participantIds", pair)
                put("text", text.take(4000))
                put("messageType", messageType)
                if (skill != null) {
                    put("skillSlug", sanitizeSkillSlug(skill.slug).take(40))
                    put("skillTitle", skill.title.trim().take(80))
                    put("skillDescription", skill.description.trim().take(240))
                    put("skillInstructions", skill.instructions.trim().take(4000))
                }
                if (media != null) {
                    put("mediaData", media.mediaData)
                    if (media.mediaThumbData.isNotEmpty()) put("mediaThumbData", media.mediaThumbData)
                    if (media.mediaDurationMs > 0L) put("mediaDurationMs", media.mediaDurationMs.coerceAtMost(600_000L))
                    if (media.mediaMime.isNotEmpty()) put("mediaMime", media.mediaMime.take(64))
                }
                put("seq", seq)
                put("createdAt", FieldValue.serverTimestamp())
            }

            // Ensure thread header exists or update metadata cleanly, then write message.
            val threadSnap = runCatching { threadRef.get().await() }.getOrNull()
            val batch = db.batch()
            val readKey = if (isSlotA) "readSeqA" else "readSeqB"
            val typingKey = if (isSlotA) "typingAtA" else "typingAtB"
            if (threadSnap != null && threadSnap.exists()) {
                batch.update(
                    threadRef,
                    mapOf(
                        "lastSenderId" to uid,
                        "lastMessageText" to previewText.take(240),
                        "lastMessageType" to messageType,
                        readKey to seq,
                        typingKey to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    threadRef,
                    mapOf(
                        "participantIds" to pair,
                        "lastSenderId" to uid,
                        "lastMessageText" to previewText.take(240),
                        "lastMessageType" to messageType,
                        "readSeqA" to (if (isSlotA) seq else 0L),
                        "readSeqB" to (if (!isSlotA) seq else 0L),
                        "typingAtA" to 0L,
                        "typingAtB" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "dmThreads/$threadId")
            Result.failure(e)
        }
    }

    fun observeMyNotifications(userId: String): Flow<List<SocialNotificationDoc>> = flow {
        emitAll(
            notificationsCol(userId)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocialNotificationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/notifications")
                    emit(emptyList())
                }
        )
    }

    suspend fun sendSocialNotification(
        recipientUid: String,
        actorUid: String,
        actorName: String,
        actorUsername: String,
        actorPhotoUrl: String?,
        actorAvatarData: String? = null,
        actorIsDev: Boolean,
        type: String,
        message: String
    ): Result<Unit> {
        if (recipientUid.isBlank() || actorUid.isBlank() || recipientUid == actorUid) {
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            check(uid == actorUid)
            val safePhoto = actorPhotoUrl?.trim()?.takeIf { it.startsWith("https://") }?.take(500).orEmpty()
            val safeAvatarData = actorAvatarData?.takeIf { it.isNotEmpty() && it.length <= 80_000 }.orEmpty()
            val payload = buildMap<String, Any> {
                put("recipientUid", recipientUid)
                put("actorUid", uid)
                put("actorName", actorName.trim().ifBlank { "Pengguna Mel" }.take(120))
                put("actorUsername", normalizeUsername(actorUsername).take(32))
                if (safePhoto.isNotEmpty()) put("actorPhotoUrl", safePhoto)
                if (safeAvatarData.isNotEmpty()) put("actorAvatarData", safeAvatarData)
                put("actorIsDev", actorIsDev && isDevAccountEmail(auth.currentUser?.email, auth.currentUser?.isEmailVerified == true))
                put("type", type)
                put("message", message.trim().ifBlank { "berinteraksi dengan Anda" }.take(240))
                put("createdAt", FieldValue.serverTimestamp())
            }
            notificationsCol(recipientUid).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$recipientUid/notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(userId: String, notifId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId && notifId.isNotBlank())
            notificationsCol(uid).document(notifId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/notifications/$notifId")
            Result.failure(e)
        }
    }

    fun observeOwnerBroadcasts(): Flow<List<OwnerBroadcastDoc>> = flow {
        emitAll(
            ownerBroadcastsCol()
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OwnerBroadcastDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "ownerBroadcasts")
                    emit(emptyList())
                }
        )
    }

    suspend fun createOwnerBroadcast(
        authorName: String,
        authorUsername: String,
        authorPhotoUrl: String?,
        authorAvatarData: String? = null,
        category: BroadcastCategory,
        title: String,
        message: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (!isDevAccountEmail(auth.currentUser?.email, auth.currentUser?.isEmailVerified == true)) {
                return Result.failure(IllegalStateException("Hanya akun DEV owner yang dapat mengirim pengumuman resmi."))
            }
            val safeTitle = title.trim().take(100)
            val safeMessage = message.trim().take(500)
            if (safeTitle.isEmpty() || safeMessage.isEmpty()) {
                return Result.failure(IllegalArgumentException("Judul dan pesan pengumuman tidak boleh kosong."))
            }
            val safePhoto = authorPhotoUrl?.trim()?.takeIf { it.startsWith("https://") }?.take(500).orEmpty()
            val safeAvatarData = authorAvatarData?.takeIf { it.isNotEmpty() && it.length <= 80_000 }.orEmpty()
            val payload = buildMap<String, Any> {
                put("authorUid", uid)
                put("authorName", authorName.trim().ifBlank { "Owner Mel AI" }.take(120))
                put("authorUsername", normalizeUsername(authorUsername).ifBlank { "mel" }.take(32))
                if (safePhoto.isNotEmpty()) put("authorPhotoUrl", safePhoto)
                if (safeAvatarData.isNotEmpty()) put("authorAvatarData", safeAvatarData)
                put("category", category.raw)
                put("title", safeTitle)
                put("message", safeMessage)
                put("createdAt", FieldValue.serverTimestamp())
            }
            ownerBroadcastsCol().document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "ownerBroadcasts")
            Result.failure(e)
        }
    }

    suspend fun deleteOwnerBroadcast(broadcastId: String): Result<Unit> {
        return try {
            requireUserId()
            if (!isDevAccountEmail(auth.currentUser?.email, auth.currentUser?.isEmailVerified == true)) {
                return Result.failure(IllegalStateException("Hanya akun DEV owner yang dapat menghapus pengumuman."))
            }
            ownerBroadcastsCol().document(broadcastId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "ownerBroadcasts/$broadcastId")
            Result.failure(e)
        }
    }
}
