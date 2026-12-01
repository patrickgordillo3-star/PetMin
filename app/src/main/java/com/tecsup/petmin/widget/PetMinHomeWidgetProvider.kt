package com.tecsup.petmin.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Preserve the existing provider component so installed widgets keep their IDs. */
class PetMinHomeWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PetMinHomeWidget()

    companion object {
        const val EXTRA_OPEN_FEEDING = "com.tecsup.petmin.widget.OPEN_FEEDING"

        fun requestUpdate(context: Context) {
            val provider = ComponentName(context, PetMinHomeWidgetProvider::class.java)
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(provider)
            if (ids.isEmpty()) return
            // Glance handles the broadcast's asynchronous lifecycle and background composition.
            context.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                component = provider
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
    }
}
