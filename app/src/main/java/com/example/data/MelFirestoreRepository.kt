package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MelFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun usernameDoc(username: String) = db.collection("usernames").document(username)

    private fun conversationsCol(uid: String) = userDoc(uid).collection("conversations")

    private fun messagesCol(uid: String, convId: String) =
        conversationsCol(uid).document(convId).collection("messages")

    private fun isVerifiedDevUser(): Boolean {
        val user = auth.currentUser ?: return false
        return isDevAccountEmail(user.email, user.isEmailVerified)
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Akun berubah saat memuat profil." }
            val existingSnap = userDoc(uid).get().await()
            if (existingSnap.exists()) {
                // Ensure existing user also holds their /usernames claim if free (backfill for older accounts).
                val currentUsername = normalizeUsername(existingSnap.getString("username").orEmpty())
                if (currentUsername.length >= 3 && (currentUsername !in RESERVED_USERNAMES || isVerifiedDevUser())) {
                    try {
                        db.runTransaction { tx ->
                            val claimSnap = tx.get(usernameDoc(currentUsername))
                            if (!claimSnap.exists()) {
                                tx.set(
                                    usernameDoc(currentUsername),
                                    mapOf(
                                        "userId" to uid,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }.await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Non-fatal backfill conflict
                    }
                }
                return Result.success(Unit)
            }

            val safeName = displayName.trim().ifBlank { "Pengguna Mel" }.take(120)
            val safeEmail = email.trim().take(160)
            val isDev = isVerifiedDevUser()
            val rawBase = defaultUsernameFrom(safeName, safeEmail)
            val baseCandidate = if (rawBase in RESERVED_USERNAMES && !isDev) {
                "user_${uid.take(6).lowercase()}"
            } else {
                rawBase
            }
            val uidSuffix = uid.takeLast(5).lowercase().replace(Regex("[^a-z0-9]"), "x")
            val candidates = listOf(
                baseCandidate,
                "${baseCandidate.take(24)}_$uidSuffix",
                "mel_$uidSuffix${System.currentTimeMillis() % 1000}"
            )

            val chosenUsername = db.runTransaction { tx ->
                val userRef = userDoc(uid)
                if (tx.get(userRef).exists()) return@runTransaction null
                val picked = candidates.firstOrNull { cand ->
                    val normalized = normalizeUsername(cand)
                    normalized.length >= 3 &&
                        (normalized !in RESERVED_USERNAMES || isDev) &&
                        !tx.get(usernameDoc(normalized)).exists()
                } ?: "u_${uid.lowercase().replace(Regex("[^a-z0-9]"), "").take(12)}"

                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("username", picked)
                    put("bio", "")
                    if (safeEmail.isNotEmpty()) put("email", safeEmail)
                    put("credits", MAX_MEL_CREDITS)
                    put("lastCreditResetAt", System.currentTimeMillis())
                    put("birthDay", 0)
                    put("birthMonth", 0)
                    put("birthYear", 0)
                    put("onboardingCompleted", false)
                    put("termsAcceptedAt", 0L)
                    put("updatesOptIn", false)
                    put("preferredModel", MelModelMode.MEL_4_QUANTUM.wireValue)
                    put("darkMode", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(
                    usernameDoc(picked),
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(userRef, payload)
                picked
            }.await()
            if (chosenUsername != null || userDoc(uid).get().await().exists()) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Gagal menyiapkan profil akun."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        userId: String,
        displayName: String,
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int,
        updatesOptIn: Boolean,
        termsAcceptedAt: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = displayName.trim().ifBlank { "Pengguna Mel" }.take(120)
            val safeYear = birthYear.coerceIn(1900, 2026)
            val safeMonth = birthMonth.coerceIn(1, 12)
            val safeDay = birthDay.coerceIn(1, daysInMonth(safeMonth, safeYear))
            userDoc(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "birthDay" to safeDay,
                    "birthMonth" to safeMonth,
                    "birthYear" to safeYear,
                    "onboardingCompleted" to true,
                    "termsAcceptedAt" to termsAcceptedAt.coerceAtLeast(0L),
                    "updatesOptIn" to updatesOptIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val isDev = isVerifiedDevUser()
            val safeName = displayName.trim().ifBlank { "Pengguna Mel" }.take(120)
            val safeUsername = normalizeUsername(username)
            if (safeUsername.length < 3) {
                return Result.failure(IllegalArgumentException("Username minimal 3 karakter (huruf kecil, angka, titik, atau _)."))
            }
            if (safeUsername in RESERVED_USERNAMES && !isDev) {
                return Result.failure(IllegalArgumentException("Username @$safeUsername dicadangkan khusus untuk sistem."))
            }
            val safeBio = bio.trim().take(200)
            val hasBirth = birthDay in 1..31 && birthMonth in 1..12 && birthYear in 1900..2026

            db.runTransaction { tx ->
                val userRef = userDoc(uid)
                val userSnap = tx.get(userRef)
                val oldUsername = normalizeUsername(userSnap.getString("username").orEmpty())
                val newClaimRef = usernameDoc(safeUsername)
                val newClaimSnap = tx.get(newClaimRef)
                val oldClaimRef = if (oldUsername.isNotEmpty() && oldUsername != safeUsername) {
                    usernameDoc(oldUsername)
                } else null
                val oldClaimSnap = oldClaimRef?.let { tx.get(it) }

                if (newClaimSnap.exists() && newClaimSnap.getString("userId") != uid) {
                    throw IllegalStateException("Username @$safeUsername sudah dipakai pengguna lain.")
                }

                if (!newClaimSnap.exists()) {
                    tx.set(
                        newClaimRef,
                        mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (oldClaimRef != null && oldClaimSnap != null && oldClaimSnap.exists() &&
                    oldClaimSnap.getString("userId") == uid
                ) {
                    tx.delete(oldClaimRef)
                }

                val payload = if (hasBirth) {
                    val maxDay = daysInMonth(birthMonth, birthYear)
                    mapOf(
                        "displayName" to safeName,
                        "username" to safeUsername,
                        "bio" to safeBio,
                        "birthDay" to birthDay.coerceIn(1, maxDay),
                        "birthMonth" to birthMonth,
                        "birthYear" to birthYear,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "displayName" to safeName,
                        "username" to safeUsername,
                        "bio" to safeBio,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                tx.update(userRef, payload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCredits(userId: String, newCredits: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clamped = newCredits.coerceIn(0L, 100000L)
            userDoc(uid).update(
                mapOf(
                    "credits" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCreditsWithResetTime(
        userId: String,
        newCredits: Long,
        resetTimestampMs: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clamped = newCredits.coerceIn(0L, 100000L)
            userDoc(uid).update(
                mapOf(
                    "credits" to clamped,
                    "lastCreditResetAt" to resetTimestampMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredModel(userId: String, modelMode: MelModelMode): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).update(
                mapOf(
                    "preferredModel" to modelMode.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDarkMode(userId: String, darkMode: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).update(
                mapOf(
                    "darkMode" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeConversations(userId: String): Flow<List<ConversationDoc>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/conversations"
        emitAll(
            conversationsCol(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConversationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createConversation(
        userId: String,
        title: String,
        mode: AppMode,
        modelMode: MelModelMode,
        preview: String
    ): Result<String> {
        val basePath = "users/$userId/conversations"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = conversationsCol(uid).document()
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Obrolan baru" }.take(120),
                "mode" to mode.wireValue,
                "modelMode" to modelMode.wireValue,
                "lastMessagePreview" to preview.trim().take(240),
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun updateConversationMeta(
        userId: String,
        convId: String,
        preview: String,
        mode: AppMode,
        modelMode: MelModelMode
    ): Result<Unit> {
        val path = "users/$userId/conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(convId.isNotBlank())
            conversationsCol(uid).document(convId).update(
                mapOf(
                    "lastMessagePreview" to preview.trim().take(240),
                    "mode" to mode.wireValue,
                    "modelMode" to modelMode.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameConversation(userId: String, convId: String, newTitle: String): Result<Unit> {
        val path = "users/$userId/conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = newTitle.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Judul tidak boleh kosong." }
            conversationsCol(uid).document(convId).update(
                mapOf(
                    "title" to safeTitle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinConversation(userId: String, convId: String, pinned: Boolean): Result<Unit> {
        val path = "users/$userId/conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            conversationsCol(uid).document(convId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversationWithMessages(userId: String, convId: String): Result<Unit> {
        val path = "users/$userId/conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val msgs = messagesCol(uid, convId).get().await()
            val batch = db.batch()
            for (doc in msgs.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(conversationsCol(uid).document(convId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String, convId: String): Flow<List<ChatMessageDoc>> = flow {
        require(userId.isNotBlank() && convId.isNotBlank())
        val path = "users/$userId/conversations/$convId/messages"
        emitAll(
            messagesCol(userId, convId)
                .orderBy("seq", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMessage(
        userId: String,
        convId: String,
        role: String,
        text: String,
        modelName: String,
        seq: Long,
        attachmentLabels: List<String> = emptyList(),
        cotSummary: String? = null,
        cotDurationText: String? = null
    ): Result<String> {
        val path = "users/$userId/conversations/$convId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = messagesCol(uid, convId).document()
            val safeLabels = attachmentLabels.map { it.take(100) }.take(10)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("role", if (role == "assistant") "assistant" else "user")
                put("text", text.take(60000))
                put("modelName", modelName.take(64))
                put("liked", 0)
                if (safeLabels.isNotEmpty()) put("attachmentLabels", safeLabels)
                if (!cotSummary.isNullOrBlank()) put("cotSummary", cotSummary.take(4000))
                if (!cotDurationText.isNullOrBlank()) put("cotDurationText", cotDurationText.take(32))
                put("seq", seq.coerceAtLeast(0L))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageText(
        userId: String,
        convId: String,
        msgId: String,
        newText: String
    ): Result<Unit> {
        val path = "users/$userId/conversations/$convId/messages/$msgId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            messagesCol(uid, convId).document(msgId).update(
                mapOf(
                    "text" to newText.take(60000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageFeedback(
        userId: String,
        convId: String,
        msgId: String,
        liked: Int
    ): Result<Unit> {
        val path = "users/$userId/conversations/$convId/messages/$msgId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            messagesCol(uid, convId).document(msgId).update(
                mapOf(
                    "liked" to liked.coerceIn(-1, 1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessagesAfterSeq(
        userId: String,
        convId: String,
        afterSeqExclusive: Long
    ): Result<Unit> {
        val path = "users/$userId/conversations/$convId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = messagesCol(uid, convId)
                .whereGreaterThan("seq", afterSeqExclusive)
                .get()
                .await()
            if (snap.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(userId: String, convId: String, msgId: String): Result<Unit> {
        val path = "users/$userId/conversations/$convId/messages/$msgId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            messagesCol(uid, convId).document(msgId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun skillsCol(uid: String) = userDoc(uid).collection("skills")

    fun observeSkills(userId: String): Flow<List<AgentSkillDoc>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/skills"
        emitAll(
            skillsCol(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AgentSkillDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSkill(
        userId: String,
        slug: String,
        title: String,
        description: String,
        instructions: String,
        category: String = "Kustom",
        enabled: Boolean = true,
        isPreset: Boolean = false
    ): Result<Unit> {
        val safeSlug = sanitizeSkillSlug(slug)
        val path = "users/$userId/skills/$safeSlug"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (!SKILL_SLUG_REGEX.matches(safeSlug)) {
                return Result.failure(
                    IllegalArgumentException("Nama keahlian minimal 2 karakter (huruf kecil, angka, tanda -).")
                )
            }
            val safeTitle = title.trim().ifBlank { safeSlug }.take(80)
            val safeDesc = description.trim().take(240)
            val safeInstr = instructions.trim().take(4000)
            if (safeInstr.isEmpty()) {
                return Result.failure(IllegalArgumentException("Instruksi keahlian wajib diisi."))
            }
            val safeCategory = category.trim().ifBlank { "Kustom" }.take(40)
            val ref = skillsCol(uid).document(safeSlug)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to safeTitle,
                        "description" to safeDesc,
                        "instructions" to safeInstr,
                        "category" to safeCategory,
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "slug" to safeSlug,
                        "title" to safeTitle,
                        "description" to safeDesc,
                        "instructions" to safeInstr,
                        "category" to safeCategory,
                        "enabled" to enabled,
                        "isPreset" to isPreset,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSkillEnabled(userId: String, skillSlug: String, enabled: Boolean): Result<Unit> {
        val safeSlug = sanitizeSkillSlug(skillSlug)
        val path = "users/$userId/skills/$safeSlug"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            skillsCol(uid).document(safeSlug).update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSkill(userId: String, skillSlug: String): Result<Unit> {
        val safeSlug = sanitizeSkillSlug(skillSlug)
        val path = "users/$userId/skills/$safeSlug"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            skillsCol(uid).document(safeSlug).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
