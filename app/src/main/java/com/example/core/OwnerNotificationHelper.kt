package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BroadcastCategory
import com.example.data.OwnerBroadcastDoc

object OwnerNotificationHelper {
    private const val TAG = "MelNotif"
    // v2 channel resets importance/sound/heads-up cleanly on devices that cached an older channel.
    const val CHANNEL_ID = "mel_owner_broadcasts_v2"
    private const val CHANNEL_NAME = "Pembaruan & Status Mel AI"
    private const val CHANNEL_DESC = "Pemberitahuan resmi dari owner Mel AI tentang pembaruan aplikasi dan status server."
    private const val PREFS_NAME = "mel_owner_notif_prefs"
    private const val KEY_SEEN_IDS = "seen_broadcast_ids"
    private const val KEY_PROMPTED_PERMISSION = "prompted_post_notifications"
    private const val MAX_SEEN_IDS = 50
    private const val MEL_ACCENT_COLOR = 0xFF06B6D4.toInt()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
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
                    .onFailure { Log.e(TAG, "Gagal membuat channel owner", it) }
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Checks both Android 13+ runtime permission AND the system app-level notification toggle.
     */
    fun canPostNotifications(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        return runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }
            .getOrDefault(false)
    }

    fun shouldPromptNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (hasNotificationPermission(context)) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getBoolean(KEY_PROMPTED_PERMISSION, false)
    }

    fun markPermissionPrompted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_PROMPTED_PERMISSION, true).apply()
    }

    /**
     * Memposting notifikasi sistem Android untuk broadcast resmi owner/DEV
     * (pembaruan aplikasi, status server, pengumuman).
     */
    fun postOwnerBroadcastIfNew(
        context: Context,
        broadcast: OwnerBroadcastDoc
    ) {
        if (broadcast.id.isBlank()) return
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Lewati broadcast ${broadcast.id}: izin notifikasi nonaktif")
            return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenRaw = prefs.getString(KEY_SEEN_IDS, "").orEmpty()
        val seenList = seenRaw.split(",").filter { it.isNotBlank() }.toMutableList()
        if (broadcast.id in seenList) return

        ensureChannel(context)

        val category = BroadcastCategory.fromRaw(broadcast.category)
        val ownerLabel = if (broadcast.authorUsername.isNotBlank()) {
            "@${broadcast.authorUsername}"
        } else {
            broadcast.authorName.ifBlank { "Owner Mel AI" }
        }
        val contentTitle = "${category.badgeLabel} · ${broadcast.title}"
        val contentText = "$ownerLabel: ${broadcast.message}"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            broadcast.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_melai)
            .setColor(MEL_ACCENT_COLOR)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val posted = runCatching {
            NotificationManagerCompat.from(context).notify(
                broadcast.id.hashCode(),
                notification
            )
        }.onFailure { err ->
            Log.e(TAG, "Gagal menampilkan notifikasi broadcast ${broadcast.id}", err)
        }.isSuccess

        // Only mark seen after notify() succeeded so transient failures can retry.
        if (posted) {
            seenList.add(0, broadcast.id)
            prefs.edit().putString(KEY_SEEN_IDS, seenList.take(MAX_SEEN_IDS).joinToString(",")).apply()
        }
    }

    const val EXTRA_OPEN_APP_UPDATE = "extra_open_app_update"
    private const val KEY_SEEN_RELEASE_CODE = "seen_release_version_code"

    /**
     * Memposting notifikasi sistem Android saat versi APK terbaru lebih tinggi
     * dari versi terpasang di perangkat. Ketuk notifikasi membuka Pengaturan pembaruan.
     */
    fun postAppUpdateIfNew(
        context: Context,
        release: AppReleaseDoc,
        installedVersionCode: Long
    ) {
        if (release.versionCode <= installedVersionCode || release.versionName.isBlank()) return
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Lewati notif update v${release.versionName}: izin notifikasi nonaktif")
            return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeenCode = prefs.getLong(KEY_SEEN_RELEASE_CODE, 0L)
        if (release.versionCode <= lastSeenCode) return

        ensureChannel(context)

        val title = "Pembaruan Mel AI v${release.versionName}"
        val body = release.changelog.trim().ifBlank {
            "Versi baru sudah tersedia. Ketuk untuk memperbarui langsung dari dalam aplikasi."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_APP_UPDATE, true)
        }
        val notifId = ("mel_update_${release.versionCode}").hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_melai)
            .setColor(MEL_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val posted = runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }.onFailure { err ->
            Log.e(TAG, "Gagal menampilkan notifikasi update v${release.versionName}", err)
        }.isSuccess

        if (posted) {
            prefs.edit().putLong(KEY_SEEN_RELEASE_CODE, release.versionCode).apply()
        }
    }
}
