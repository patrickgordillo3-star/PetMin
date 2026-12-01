package com.tecsup.petmin.data.learn

import android.content.Context
import com.tecsup.petmin.BuildConfig
import com.tecsup.petmin.data.auth.AccountStorage
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object LearnStoreConfig {
    const val EMULATOR = "http://10.0.2.2:8081"
    const val USB = "http://127.0.0.1:8081"
    private fun preferences(context: Context) = context.getSharedPreferences("petmin_learn_${AccountStorage.suffix(context)}", Context.MODE_PRIVATE)
    fun baseUrl(context: Context) = preferences(context).getString("base_url", EMULATOR) ?: EMULATOR
    fun save(context: Context, value: String) {
        preferences(context).edit().putString("base_url", normalize(value, BuildConfig.DEBUG)).apply()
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
