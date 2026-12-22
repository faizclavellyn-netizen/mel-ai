package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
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
    val avatarData: String = "",
    val bannerData: String = "",
    val noteText: String = "",
    @get:PropertyName("isDev")
    @PropertyName("isDev")
    val isDev: Boolean = false,
    val joinedAt: Timestamp? = null,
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

@Keep
@IgnoreExtraProperties
data class SocialNotificationDoc(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val actorUid: String = "",
    val actorName: String = "Pengguna Mel",
    val actorUsername: String = "",
    val actorPhotoUrl: String = "",
    val actorAvatarData: String = "",
    val actorIsDev: Boolean = false,
    val type: String = "follow",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnerBroadcastDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "Owner Mel AI",
    val authorUsername: String = "mel",
    val authorPhotoUrl: String = "",
    val authorAvatarData: String = "",
    val category: String = "update",
    val title: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

const val DEV_DISPLAY_FOLLOWERS = 8880
const val DEV_DISPLAY_FOLLOWING = 5
const val DEV_DISPLAY_FOLLOWERS_TEXT = "8.88k"
const val DEV_DISPLAY_FOLLOWING_TEXT = "5"

fun formatCountId(count: Int): String {
    if (count < 1000) return count.toString()
    val raw = count.toString()
    val sb = StringBuilder()
    var digitCount = 0
    for (i in raw.lastIndex downTo 0) {
        if (digitCount > 0 && digitCount % 3 == 0) sb.append('.')
        sb.append(raw[i])
        digitCount++
    }
    return sb.reverse().toString()
}

enum class BroadcastCategory(val raw: String, val badgeLabel: String) {
    UPDATE("update", "Pembaruan"),
    SERVER("server", "Status Server"),
    INFO("info", "Info Owner");

    companion object {
        fun fromRaw(raw: String): BroadcastCategory =
            entries.firstOrNull { it.raw == raw } ?: INFO
    }
}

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
    NOTIFICATIONS("Notifikasi"),
    EXPLORE("Cari"),
    FRIENDS("Kontak")
}
