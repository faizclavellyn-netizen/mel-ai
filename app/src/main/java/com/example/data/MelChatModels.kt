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
    @get:PropertyName("isOnline")
    @PropertyName("isOnline")
    val isOnline: Boolean = false,
    val lastSeenAt: Timestamp? = null,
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
    val readSeqA: Long = 0L,
    val readSeqB: Long = 0L,
    val typingAtA: Long = 0L,
    val typingAtB: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun peerIdFor(myUid: String): String =
        participantIds.firstOrNull { it != myUid }.orEmpty()

    fun isSlotA(uid: String): Boolean =
        participantIds.isNotEmpty() && participantIds[0] == uid

    fun peerReadSeqFor(myUid: String): Long =
        if (participantIds.size < 2) 0L
        else if (participantIds[0] == myUid) readSeqB else readSeqA

    fun peerTypingAtFor(myUid: String): Long =
        if (participantIds.size < 2) 0L
        else if (participantIds[0] == myUid) typingAtB else typingAtA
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
    val mediaData: String = "",
    val mediaThumbData: String = "",
    val mediaDurationMs: Long = 0L,
    val mediaMime: String = "",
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

const val PRESENCE_ONLINE_WINDOW_MS = 75_000L
const val TYPING_ACTIVE_WINDOW_MS = 6_500L

fun isProfileEffectivelyOnline(profile: PublicProfileDoc?, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (profile == null || !profile.isOnline) return false
    val lastMs = profile.lastSeenAt?.toDate()?.time ?: return false
    return (nowMs - lastMs) in -15_000L..PRESENCE_ONLINE_WINDOW_MS
}

fun formatPresenceLabel(profile: PublicProfileDoc?, nowMs: Long = System.currentTimeMillis()): String {
    if (isProfileEffectivelyOnline(profile, nowMs)) return "Online"
    val lastDate = profile?.lastSeenAt?.toDate() ?: return "Offline"
    val locale = java.util.Locale.forLanguageTag("id-ID")
    val timeFmt = java.text.SimpleDateFormat("HH:mm", locale)
    val dayCalNow = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val dayCalLast = java.util.Calendar.getInstance().apply { time = lastDate }
    val sameYear = dayCalNow.get(java.util.Calendar.YEAR) == dayCalLast.get(java.util.Calendar.YEAR)
    val dayDiff = dayCalNow.get(java.util.Calendar.DAY_OF_YEAR) - dayCalLast.get(java.util.Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Terakhir dilihat jam ${timeFmt.format(lastDate)}"
        sameYear && dayDiff == 1 -> "Terakhir dilihat kemarin ${timeFmt.format(lastDate)}"
        else -> {
            val dateFmt = java.text.SimpleDateFormat("d MMM HH:mm", locale)
            "Terakhir dilihat ${dateFmt.format(lastDate)}"
        }
    }
}

fun formatDurationMmSs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}
