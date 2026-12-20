package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PublicProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Pengguna Mel",
    val username: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val noteText: String = "",
    val isDev: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowDoc(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DmThreadDoc(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val lastSenderId: String = "",
    val lastMessageText: String = "",
    val lastMessageType: String = "text",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun peerIdFor(myUid: String): String =
        participantIds.firstOrNull { it != myUid }.orEmpty()
}

@Keep
@IgnoreExtraProperties
data class DmMessageDoc(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val skillSlug: String = "",
    val skillTitle: String = "",
    val skillDescription: String = "",
    val skillInstructions: String = "",
    val seq: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUserDoc(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun followDocIdFor(followerId: String, targetId: String): String =
    "${followerId}_${targetId}"

fun dmParticipantsFor(uidA: String, uidB: String): List<String> =
    if (uidA <= uidB) listOf(uidA, uidB) else listOf(uidB, uidA)

fun dmThreadIdFor(uidA: String, uidB: String): String {
    val pair = dmParticipantsFor(uidA, uidB)
    return "${pair[0]}_${pair[1]}"
}

enum class MelChatTab(val label: String) {
    INBOX("Pesan"),
    REQUESTS("Permintaan"),
    EXPLORE("Jelajahi"),
    FRIENDS("Teman")
}
