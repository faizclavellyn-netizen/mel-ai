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
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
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
    const val CHANNEL_ID = "mel_chat_messages"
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
    private const val KEY_SEEDED = "seeded_initial_threads_v1"
    private const val KEY_SEEN_KEYS = "seen_dm_notif_keys"
    private const val MAX_SEEN_KEYS = 80

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Seeds existing thread timestamps on first observation so upgrading users
     * aren't flooded by old chat history as brand-new notifications.
     */
    fun seedExistingThreadsIfNeeded(context: Context, myUid: String, threads: List<DmThreadDoc>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEEDED, false)) return
        val keys = threads.mapNotNull { thread ->
            if (thread.id.isBlank() || thread.lastSenderId.isBlank()) null
            else threadEventKey(thread, myUid)
        }.take(MAX_SEEN_KEYS)
        prefs.edit()
            .putBoolean(KEY_SEEDED, true)
            .putString(KEY_SEEN_KEYS, keys.joinToString(","))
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
        if (!OwnerNotificationHelper.hasNotificationPermission(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val eventKey = threadEventKey(thread, myUid)
        val seenList = prefs.getString(KEY_SEEN_KEYS, "").orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableList()

        if (eventKey in seenList) return
        seenList.add(0, eventKey)
        prefs.edit().putString(KEY_SEEN_KEYS, seenList.take(MAX_SEEN_KEYS).joinToString(",")).apply()

        // Suppress popup notification only if the user is actively looking at this exact DM right now.
        if (isViewingThisPeerInForeground) return

        ensureChannel(context)

        val peerUid = thread.peerIdFor(myUid)
        val usernameClean = peerProfile?.username?.trim()?.removePrefix("@")?.takeIf { it.isNotBlank() }
        val senderHeader = if (usernameClean != null) {
            "@$usernameClean"
        } else {
            peerProfile?.displayName?.ifBlank { "Pengguna Mel" } ?: "Pengguna Mel"
        }
        val bodyText = when (thread.lastMessageType) {
            "image" -> thread.lastMessageText.ifBlank { "📷 Mengirim foto" }
            "video" -> thread.lastMessageText.ifBlank { "🎥 Mengirim video" }
            "skill" -> thread.lastMessageText.ifBlank { "Membagikan keahlian Agent" }
            else -> thread.lastMessageText.ifBlank { "Pesan baru" }
        }

        val avatarBitmap = buildCircularAvatarBitmap(
            context = context,
            displayName = peerProfile?.displayName ?: usernameClean ?: "M",
            avatarData = peerProfile?.avatarData,
            photoUrl = peerProfile?.photoUrl,
            sizePx = dpToPx(context, 44f)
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

        val customViews = RemoteViews(context.packageName, R.layout.notification_melchat).apply {
            setImageViewBitmap(R.id.notif_avatar, avatarBitmap)
            setTextViewText(R.id.notif_username, senderHeader)
            setTextViewText(R.id.notif_text, bodyText)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(senderHeader)
            .setContentText(bodyText)
            .setCustomContentView(customViews)
            .setCustomBigContentView(customViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .addAction(replyAction)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                notificationIdFor(thread.id),
                notification
            )
        }
    }

    fun updateNotificationAfterReply(
        context: Context,
        threadId: String,
        peerUsernameHeader: String,
        replyText: String
    ) {
        if (!OwnerNotificationHelper.hasNotificationPermission(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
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
        context: Context,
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

        // Center-crop square source bounds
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
