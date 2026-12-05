package com.example.notifications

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

object NotificationHelper {
    const val CHANNEL_BREAKING = "haberai_breaking_channel"
    const val CHANNEL_BULLETIN = "haberai_bulletin_channel"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val breakingChannel = NotificationChannel(
                CHANNEL_BREAKING,
                "Son Dakika Yapay Zeka & Teknoloji",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Ulusal haber ajanslarından filtrelenen kritik gelişmeler"
                enableVibration(true)
            }

            val bulletinChannel = NotificationChannel(
                CHANNEL_BULLETIN,
                "Günlük Haber Bültenleri",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Sabah ve akşam derlenen eğitim, teknoloji ve yapay zeka bültenleri"
            }

            manager.createNotificationChannel(breakingChannel)
            manager.createNotificationChannel(bulletinChannel)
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

    fun sendInstantNotification(
        context: Context,
        title: String,
        message: String,
        isBulletin: Boolean = false
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isBulletin) CHANNEL_BULLETIN else CHANNEL_BREAKING
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(
                if (isBulletin) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
