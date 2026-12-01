package com.tecsup.petmin.data.auth

import android.content.Context
import android.app.NotificationManager
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.PetMinReminderScheduler
import com.tecsup.petmin.widget.PetMinHomeWidgetProvider
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface AccountDataSession { suspend fun useAccount(uid: String?) }

object AccountStorage {
    private fun preferences(context: Context) = context.applicationContext
        .getSharedPreferences("petmin_account_scope", Context.MODE_PRIVATE)

    fun activeUid(context: Context): String? = preferences(context).getString("active_uid", null)
    fun legacyOwner(context: Context): String? = preferences(context).getString("legacy_owner", null)
    fun databaseName(context: Context): String = AccountStorageNames.databaseName(activeUid(context), legacyOwner(context))
    fun suffix(context: Context): String = activeUid(context)?.let(AccountStorageNames::key) ?: "signed_out"

    fun observeUid(context: Context) = callbackFlow<String?> {
        val settings = preferences(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "active_uid") trySend(activeUid(context))
        }
        settings.registerOnSharedPreferenceChangeListener(listener)
        trySend(activeUid(context))
        awaitClose { settings.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    internal fun select(context: Context, uid: String?) {
        val preferences = preferences(context)
        val editor = preferences.edit()
        if (uid != null && !preferences.contains("legacy_owner") && context.getDatabasePath("petmin.db").exists()) {
            editor.putString("legacy_owner", uid)
        }
        check(editor.putString("active_uid", uid).commit()) { "No se pudo guardar la sesión local" }
    }
}

class AndroidAccountDataSession(private val context: Context) : AccountDataSession {
    override suspend fun useAccount(uid: String?) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (AccountStorage.activeUid(context) != uid) {
                val outgoing = PetMinDatabase.getInstance(context).feedingScheduleDao().observeSchedules().first()
                val scheduler = PetMinReminderScheduler(context)
                outgoing.forEach { scheduler.cancel(it.id) }
                AccountStorage.select(context, uid)
                context.getSystemService(NotificationManager::class.java).cancelAll()
            }
            PetMinHomeWidgetProvider.requestUpdate(context)
        }
    }

    private companion object { val mutex = Mutex() }
}
