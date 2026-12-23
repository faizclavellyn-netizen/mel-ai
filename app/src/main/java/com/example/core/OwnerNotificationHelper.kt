package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BroadcastCategory
import com.example.data.OwnerBroadcastDoc

object OwnerNotificationHelper {
    private const val CHANNEL_ID = "mel_owner_broadcasts"
    private const val CHANNEL_NAME = "Pembaruan & Status Mel AI"
    private const val CHANNEL_DESC = "Pemberitahuan resmi dari owner Mel AI tentang pembaruan aplikasi dan status server."
    private const val PREFS_NAME = "mel_owner_notif_prefs"
    private const val KEY_SEEN_IDS = "seen_broadcast_ids"
    private const val KEY_PROMPTED_PERMISSION = "prompted_post_notifications"
    private const val MAX_SEEN_IDS = 50

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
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
     * Memposting notifikasi sistem Android HANYA untuk broadcast resmi owner/DEV
     * (pembaruan aplikasi, status server, pengumuman), bukan chat/ikuti/cek profil.
     */
    fun postOwnerBroadcastIfNew(
        context: Context,
        broadcast: OwnerBroadcastDoc
    ) {
        if (broadcast.id.isBlank()) return
        if (!hasNotificationPermission(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenRaw = prefs.getString(KEY_SEEN_IDS, "").orEmpty()
        val seenList = seenRaw.split(",").filter { it.isNotBlank() }.toMutableList()
        if (broadcast.id in seenList) return

        seenList.add(0, broadcast.id)
        val trimmed = seenList.take(MAX_SEEN_IDS)
        prefs.edit().putString(KEY_SEEN_IDS, trimmed.joinToString(",")).apply()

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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            broadcast.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                broadcast.id.hashCode(),
                notification
            )
        }
    }

    const val EXTRA_OPEN_APP_UPDATE = "extra_open_app_update"
    private const val KEY_SEEN_RELEASE_CODE = "seen_release_version_code"

    /**
     * Memposting notifikasi sistem Android saat versi APK terbaru lebih tinggi
     * dari versi terpasang di perangkat. Ketuk notifikasi membuka dialog update in-app.
     */
    fun postAppUpdateIfNew(
        context: Context,
        release: AppReleaseDoc,
        installedVersionCode: Long
    ) {
        if (release.versionCode <= installedVersionCode || release.versionName.isBlank()) return
        if (!hasNotificationPermission(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeenCode = prefs.getLong(KEY_SEEN_RELEASE_CODE, 0L)
        if (release.versionCode <= lastSeenCode) return

        prefs.edit().putLong(KEY_SEEN_RELEASE_CODE, release.versionCode).apply()
        ensureChannel(context)

        val title = "Pembaruan Mel AI v${release.versionName}"
        val body = release.changelog.trim().ifBlank {
            "Versi baru sudah tersedia. Ketuk untuk memperbarui langsung dari dalam aplikasi."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_APP_UPDATE, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("mel_update_${release.versionCode}").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                ("mel_update_${release.versionCode}").hashCode(),
                notification
            )
        }
    }
}
