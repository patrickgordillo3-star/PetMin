package com.tecsup.petmin.data.auth

import java.security.MessageDigest

object AccountStorageNames {
    fun key(uid: String): String = MessageDigest.getInstance("SHA-256")
        .digest(uid.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    fun databaseName(uid: String?, legacyOwner: String?): String = when {
        uid == null -> "petmin_signed_out.db"
        uid == legacyOwner -> "petmin.db"
        else -> "petmin_user_${key(uid)}.db"
    }
}
