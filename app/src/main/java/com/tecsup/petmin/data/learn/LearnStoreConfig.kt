package com.tecsup.petmin.data.learn

import android.content.Context
import com.tecsup.petmin.BuildConfig
import com.tecsup.petmin.data.auth.AccountStorage
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object LearnStoreConfig {
    const val SERVER = "https://petmin-iot.duckdns.org"
    const val EMULATOR = "http://10.0.2.2:8081"
    const val USB = "http://127.0.0.1:8081"
    private fun preferences(context: Context) = context.getSharedPreferences("petmin_learn_${AccountStorage.suffix(context)}", Context.MODE_PRIVATE)
    fun baseUrl(context: Context): String {
        val settings = preferences(context)
        val saved = settings.getString("base_url", null)
        if (!settings.getBoolean("internet_default_v1", false)) {
            val address = migrateLocalDefault(saved)
            settings.edit().putString("base_url", address).putBoolean("internet_default_v1", true).apply()
            return address
        }
        return saved ?: SERVER
    }
    internal fun migrateLocalDefault(saved: String?): String = when (saved?.trimEnd('/')) {
        null, EMULATOR, USB -> SERVER
        else -> requireNotNull(saved)
    }
    fun save(context: Context, value: String) {
        preferences(context).edit().putString("base_url", normalize(value, BuildConfig.DEBUG))
            .putBoolean("internet_default_v1", true).apply()
    }
    fun normalize(value: String, allowLocalHttp: Boolean): String {
        val url = value.trim().trimEnd('/').toHttpUrlOrNull()
        require(url != null && url.username.isEmpty() && url.password.isEmpty() && url.encodedPath == "/" && url.query == null && url.fragment == null) {
            "Escribe solo la dirección del servidor, sin rutas ni credenciales."
        }
        require(url.isHttps || (allowLocalHttp && url.host in setOf("127.0.0.1", "localhost", "10.0.2.2", "::1"))) {
            "Usa HTTPS. En desarrollo se permite HTTP únicamente por USB o con el emulador."
        }
        return url.toString().trimEnd('/')
    }
}
