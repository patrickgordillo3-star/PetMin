package com.tecsup.petmin.activities

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.tecsup.petmin.MainActivity
import com.tecsup.petmin.R

class FloatingPetBubbleService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Recordatorio de mascota"
        val timeStr = intent?.getStringExtra(EXTRA_TIME) ?: ""

        createNotificationChannel()
        val notification = buildNotification(title, timeStr)
        startForeground(NOTIFICATION_ID, notification)

        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios de Actividades PetMin",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de paseos, vacunas y cuidados de tu mascota"
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, timeStr: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (timeStr.isNotEmpty()) "Hora programada: $timeStr" else "¡Es hora del cuidado de tu mascota!"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🐾 $title")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_TYPE = "extra_type"
        const val EXTRA_TIME = "extra_time"
        private const val CHANNEL_ID = "pet_activity_bubble_channel"
        private const val NOTIFICATION_ID = 2024
    }
}
