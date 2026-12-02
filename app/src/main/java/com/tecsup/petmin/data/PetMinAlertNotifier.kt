package com.tecsup.petmin.data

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
import com.tecsup.petmin.MainActivity
import com.tecsup.petmin.R

class PetMinAlertNotifier(private val context: Context) {

    companion object {
        const val CHANNEL_DISPENSER = "dispenser_alerts"
        const val CHANNEL_MAINTENANCE = "adult_maintenance"
        const val CHANNEL_KIDS_CARE = "kids_care_tips"

        private const val NOTIF_ID_SERVO_RESULT = 4101
        private const val NOTIF_ID_REFILL = 4102
        private const val NOTIF_ID_WATER_TIP = 4103
        private const val NOTIF_ID_TEST = 4104
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val dispenserChannel = NotificationChannel(
                CHANNEL_DISPENSER,
                "Estado del dispensador",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Confirmaciones de apertura y avisos del ESP32."
            }

            val maintenanceChannel = NotificationChannel(
                CHANNEL_MAINTENANCE,
                "Mantenimiento y recarga",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Recordatorios para adultos sobre recarga de alimento."
            }

            val kidsChannel = NotificationChannel(
                CHANNEL_KIDS_CARE,
                "Cuidados diarios de la mascota",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Consejos suaves de agua fresca y rachas para niños."
            }

            manager.createNotificationChannels(listOf(dispenserChannel, maintenanceChannel, kidsChannel))
        }
    }

    fun notifyServoApplied(petName: String?, mealName: String, isAutomaticFallback: Boolean = false) {
        val name = petName?.takeIf { it.isNotBlank() } ?: "tu mascota"
        val title = if (isAutomaticFallback) {
            "Apertura automática confirmada"
        } else {
            "Apertura confirmada para $name"
        }
        val body = if (isAutomaticFallback) {
            "El ESP32 confirmó la apertura de «$mealName» por horario. Revisa el plato; no se midió alimento entregado."
        } else {
            "¡Reto cumplido! El ESP32 confirmó la apertura de «$mealName». Revisa el plato; no se midió alimento entregado."
        }
        showNotification(
            channelId = CHANNEL_DISPENSER,
            notificationId = NOTIF_ID_SERVO_RESULT,
            title = title,
            body = body,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyServoFailed(petName: String?, mealName: String, reason: String) {
        val name = petName?.takeIf { it.isNotBlank() } ?: "tu mascota"
        showNotification(
            channelId = CHANNEL_DISPENSER,
            notificationId = NOTIF_ID_SERVO_RESULT,
            title = "Revisa el dispensador de $name",
            body = "No se confirmó la apertura de «$mealName» ($reason). Revisa el plato.",
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyRefillNeeded(petName: String?, portionsServed: Int) {
        val name = petName?.takeIf { it.isNotBlank() } ?: "tu mascota"
        showNotification(
            channelId = CHANNEL_MAINTENANCE,
            notificationId = NOTIF_ID_REFILL,
            title = "Hora de revisar el alimento",
            body = "Se registraron $portionsServed aperturas para $name. Verifica el alimento del recipiente; no se midieron porciones entregadas.",
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    fun notifyDailyWaterCheck(petName: String?) {
        val name = petName?.takeIf { it.isNotBlank() } ?: "tu mascota"
        showNotification(
            channelId = CHANNEL_KIDS_CARE,
            notificationId = NOTIF_ID_WATER_TIP,
            title = "¿$name tiene agua fresca?",
            body = "Revisa su cuenco junto a una persona adulta para mantenerlo hidratado.",
            priority = NotificationCompat.PRIORITY_LOW
        )
    }

    fun notifyTestAlert(petName: String?) {
        val name = petName?.takeIf { it.isNotBlank() } ?: "tu mascota"
        showNotification(
            channelId = CHANNEL_DISPENSER,
            notificationId = NOTIF_ID_TEST,
            title = "Notificaciones de PetMin activas",
            body = "Las alertas de comida, recarga y agua para $name funcionan correctamente en este teléfono.",
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    private fun showNotification(
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        priority: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_petmin)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
