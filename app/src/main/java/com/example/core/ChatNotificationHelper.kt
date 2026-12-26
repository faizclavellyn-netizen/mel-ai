package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DmThreadDoc
import com.example.data.ProfileMediaStore
import com.example.data.PublicProfileDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object ChatNotificationHelper {
    private const val TAG = "MelNotif"
    // v2 channel ensures fresh HIGH importance + sound + heads-up across all OEMs.
    const val CHANNEL_ID = "mel_chat_messages_v2"
    private const val CHANNEL_NAME = "Pesan MelChat"
    private const val CHANNEL_DESC = "Notifikasi pesan masuk MelChat dengan balasan langsung dari panel notifikasi."
    const val KEY_TEXT_REPLY = "melchat_direct_reply"
    const val ACTION_REPLY = "com.example.ACTION_MELCHAT_REPLY"
    const val EXTRA_OPEN_MELCHAT_PEER_UID = "extra_open_melchat_peer_uid"
    const val EXTRA_PEER_UID = "extra_peer_uid"
    const val EXTRA_MY_UID = "extra_my_uid"
    const val EXTRA_THREAD_ID = "extra_thread_id"
    const val EXTRA_SENDER_NAME = "extra_sender_name"
    const val EXTRA_SENDER_USERNAME = "extra_sender_username"

    private const val PREFS_NAME = "mel_chat_notif_prefs"
    private const val KEY_SEEDED_PREFIX = "seeded_initial_threads_v2_"
    private const val KEY_SEEN_KEYS = "seen_dm_notif_keys"
    private const val MAX_SEEN_KEYS = 80
    private const val MEL_ACCENT_COLOR = 0xFF06B6D4.toInt()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    enableLights(true)
                    setShowBadge(true)
                    setSound(soundUri, audioAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                runCatching { manager.createNotificationChannel(channel) }
                    .onFailure { Log.e(TAG, "Gagal membuat channel chat", it) }
            }
        }
    }

    /**
     * Seeds existing thread timestamps per account on first observation so upgrading users
     * aren't flooded by old chat history as brand-new notifications.
     */
    fun seedExistingThreadsIfNeeded(context: Context, myUid: String, threads: List<DmThreadDoc>) {
        if (myUid.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seededKey = "$KEY_SEEDED_PREFIX$myUid"
        if (prefs.getBoolean(seededKey, false)) return
        val existing = prefs.getString(KEY_SEEN_KEYS, "").orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
        val newKeys = threads.mapNotNull { thread ->
            if (thread.id.isBlank() || thread.lastSenderId.isBlank()) null
            else threadEventKey(thread, myUid)
        }
        val merged = (newKeys + existing).distinct().take(MAX_SEEN_KEYS)
        prefs.edit()
            .putBoolean(seededKey, true)
            .putString(KEY_SEEN_KEYS, merged.joinToString(","))
            .apply()
    }

    private fun threadEventKey(thread: DmThreadDoc, myUid: String): String {
        val ts = thread.updatedAt?.toDate()?.time ?: 0L
        return "$myUid:${thread.id}:${thread.lastSenderId}:$ts"
    }

    suspend fun postIncomingMessageIfNew(
        context: Context,
        myUid: String,
        thread: DmThreadDoc,
        peerProfile: PublicProfileDoc?,
        isViewingThisPeerInForeground: Boolean
    ) {
        if (myUid.isBlank() || thread.id.isBlank() || thread.lastSenderId.isBlank()) return
        if (thread.lastSenderId == myUid) return
        if (MelChatMutePrefs.isPeerMuted(context, thread.lastSenderId)) {
            val mutePrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = threadEventKey(thread, myUid)
            val seen = mutePrefs.getString(KEY_SEEN_KEYS, "").orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableList()
            if (key !in seen) {
                seen.add(0, key)
                mutePrefs.edit().putString(KEY_SEEN_KEYS, seen.take(MAX_SEEN_KEYS).joinToString(",")).apply()
            }
            return
        }
        if (!OwnerNotificationHelper.canPostNotifications(context)) {
            Log.w(TAG, "Lewati DM ${thread.id}: izin notifikasi nonaktif")
            return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val eventKey = threadEventKey(thread, myUid)
        val seenList = prefs.getString(KEY_SEEN_KEYS, "").orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableList()

        if (eventKey in seenList) return

        // Suppress popup notification only if the user is actively looking at this exact DM right now.
        if (isViewingThisPeerInForeground) {
            seenList.add(0, eventKey)
            prefs.edit().putString(KEY_SEEN_KEYS, seenList.take(MAX_SEEN_KEYS).joinToString(",")).apply()
            return
        }

        ensureChannel(context)

        val peerUid = thread.peerIdFor(myUid)
        val usernameClean = peerProfile?.username?.trim()?.removePrefix("@")?.takeIf { it.isNotBlank() }
        val senderHeader = if (usernameClean != null) {
            "@$usernameClean"
        } else {
            peerProfile?.displayName?.ifBlank { "Pengguna Mel" } ?: "Pengguna Mel"
        }
        val bodyText = when (thread.lastMessageType) {
            "image" -> thread.lastMessageText.ifBlank { "Mengirim foto" }
            "video" -> thread.lastMessageText.ifBlank { "Mengirim video" }
            "skill" -> thread.lastMessageText.ifBlank { "Membagikan keahlian Agent" }
            else -> thread.lastMessageText.ifBlank { "Pesan baru" }
        }

        val avatarBitmap = buildCircularAvatarBitmap(
            displayName = peerProfile?.displayName ?: usernameClean ?: "M",
            avatarData = peerProfile?.avatarData,
            photoUrl = peerProfile?.photoUrl,
            sizePx = dpToPx(context, 48f)
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_MELCHAT_PEER_UID, peerUid)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            ("open_${thread.id}").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyIntent = Intent(context, ChatReplyReceiver::class.java).apply {
            action = ACTION_REPLY
            putExtra(EXTRA_MY_UID, myUid)
            putExtra(EXTRA_PEER_UID, peerUid)
            putExtra(EXTRA_THREAD_ID, thread.id)
            putExtra(EXTRA_SENDER_NAME, peerProfile?.displayName ?: senderHeader)
            putExtra(EXTRA_SENDER_USERNAME, usernameClean.orEmpty())
        }
        val replyPendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            ("reply_${thread.id}").hashCode(),
            replyIntent,
            replyPendingFlags
        )

        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Balas pesan…")
            .build()

        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Balas",
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        // Native MessagingStyle works reliably across Samsung, Xiaomi, Oppo, Vivo, Realme, and Pixel
        // (unlike custom RemoteViews referencing adaptive mipmaps, which some OEMs silently drop).
        val selfPerson = Person.Builder().setName("Anda").build()
        val senderPerson = Person.Builder()
            .setName(senderHeader)
            .setKey(peerUid)
            .setIcon(IconCompat.createWithBitmap(avatarBitmap))
            .build()
        val msgTimeMs = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        val messagingStyle = NotificationCompat.MessagingStyle(selfPerson)
            .addMessage(bodyText, msgTimeMs, senderPerson)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_melai)
            .setColor(MEL_ACCENT_COLOR)
            .setLargeIcon(avatarBitmap)
            .setContentTitle(senderHeader)
            .setContentText(bodyText)
            .setStyle(messagingStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .addAction(replyAction)
            .build()

        val posted = runCatching {
            NotificationManagerCompat.from(context).notify(
                notificationIdFor(thread.id),
                notification
            )
        }.onFailure { err ->
            Log.e(TAG, "Gagal menampilkan notifikasi DM ${thread.id}", err)
        }.isSuccess

        if (posted) {
            seenList.add(0, eventKey)
            prefs.edit().putString(KEY_SEEN_KEYS, seenList.take(MAX_SEEN_KEYS).joinToString(",")).apply()
        }
    }

    fun updateNotificationAfterReply(
        context: Context,
        threadId: String,
        peerUsernameHeader: String,
        replyText: String
    ) {
        if (!OwnerNotificationHelper.canPostNotifications(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_melai)
            .setColor(MEL_ACCENT_COLOR)
            .setContentTitle(peerUsernameHeader)
            .setContentText("Anda: $replyText")
            .setSilent(true)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(
                notificationIdFor(threadId),
                notification
            )
        }.onFailure { err ->
            Log.e(TAG, "Gagal memperbarui notifikasi balasan $threadId", err)
        }
    }

    fun cancelChatNotification(context: Context, threadId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationIdFor(threadId))
        }
    }

    private fun notificationIdFor(threadId: String): Int =
        ("melchat_dm_$threadId").hashCode()

    private fun dpToPx(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(48)

    private suspend fun buildCircularAvatarBitmap(
        displayName: String,
        avatarData: String?,
        photoUrl: String?,
        sizePx: Int
    ): Bitmap = withContext(Dispatchers.IO) {
        val raw: Bitmap? = ProfileMediaStore.decodeBase64Bitmap(avatarData)
            ?: photoUrl?.takeIf { it.startsWith("https://") }?.let { fetchRemoteBitmap(it) }

        if (raw != null) {
            return@withContext cropToCircle(raw, sizePx)
        }
        return@withContext createInitialsCircle(displayName, sizePx)
    }

    private fun fetchRemoteBitmap(urlString: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                doInput = true
                connect()
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun cropToCircle(source: Bitmap, sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, sizePx, sizePx)
        val rectF = RectF(rect)

        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawOval(rectF, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val minSide = minOf(source.width, source.height)
        val left = (source.width - minSide) / 2
        val top = (source.height - minSide) / 2
        val srcRect = Rect(left, top, left + minSide, top + minSide)
        canvas.drawBitmap(source, srcRect, rect, paint)
        return output
    }

    private fun createInitialsCircle(displayName: String, sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                intArrayOf(Color.parseColor("#06B6D4"), Color.parseColor("#7C3AED")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val initials = displayName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "M" }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val yPos = radius - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initials, radius, yPos, textPaint)
        return output
    }
}
