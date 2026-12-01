package com.tecsup.petmin.data.esp32

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Solo guarda la credencial cifrada, excluida de copias de seguridad. */
class MqttCredentialStore(context: Context) {
    private val file = File(context.noBackupFilesDir,
        if (com.tecsup.petmin.data.auth.AccountStorage.activeUid(context) == com.tecsup.petmin.data.auth.AccountStorage.legacyOwner(context) &&
            com.tecsup.petmin.data.auth.AccountStorage.activeUid(context) != null) "mqtt-session.bin"
        else "mqtt-session-${com.tecsup.petmin.data.auth.AccountStorage.suffix(context)}.bin")
    private val alias = "petmin-mqtt-session"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    fun save(password: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        val pending = File(file.parentFile, "${file.name}.pending")
        pending.writeBytes(cipher.iv + encrypted)
        check(pending.renameTo(file)) { "No se pudo guardar la sesión MQTT" }
    }
    fun read(): String? {
        if (!file.exists()) return null
        val bytes = file.readBytes()
        require(bytes.size > 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).toString(Charsets.UTF_8)
    }
    fun clear() {
        check(!file.exists() || file.delete()) { "No se pudo borrar la sesión guardada" }
    }
}
