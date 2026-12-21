package com.rikchat.temanggungkita.notifications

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
import com.rikchat.temanggungkita.MainActivity
import com.rikchat.temanggungkita.R

/** Saluran + penampilan notifikasi Temanggung Kita (ikon daun tembakau). */
object NotificationHelper {
    const val CHANNEL_ID = "temanggung_kita"
    const val EXTRA_POST_ID = "openPostId"
    const val EXTRA_TAB = "openTab"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Temanggung Kita",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Kabar warga, komentar, konfirmasi, dan pengumuman Temanggung Kita"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun permissionGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Tampilkan satu notifikasi. [postId] terisi -> ketuk membuka postingan itu;
     * kosong -> ketuk membuka tab Notifikasi. Mengembalikan false bila izin belum ada.
     */
    fun show(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        postId: String? = null
    ): Boolean {
        if (!permissionGranted(context)) return false
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!postId.isNullOrBlank()) putExtra(EXTRA_POST_ID, postId)
            else putExtra(EXTRA_TAB, "NOTIFIKASI")
        }
        val pending = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    /** ID notifikasi stabil dari ID konten agar tidak menumpuk duplikat. */
    fun idFor(key: String): Int = (key.hashCode() and 0x3FFFFFFF) + 1000
}
