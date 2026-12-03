package com.tecsup.petmin.activities

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class PetActivityAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val serviceIntent = Intent(context, FloatingPetBubbleService::class.java).apply {
            intent.extras?.let { putExtras(it) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
