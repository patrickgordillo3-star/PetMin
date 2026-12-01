package com.tecsup.petmin.data

import android.content.Context
import com.tecsup.petmin.data.auth.AccountStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Durable reservation before publishing; a lost acknowledgement must never cause a replay. */
fun interface FreeQuizOpeningClaims {
    suspend fun claim(quizId: String): Boolean
}

class AndroidFreeQuizOpeningClaims(context: Context) : FreeQuizOpeningClaims {
    private val directory = File(context.noBackupFilesDir, "free-quiz-openings-${AccountStorage.suffix(context)}")

    override suspend fun claim(quizId: String): Boolean = withContext(Dispatchers.IO) {
        require(UUID.fromString(quizId).toString() == quizId)
        directory.mkdirs()
        check(directory.isDirectory) { "No se pudo reservar la apertura" }
        File(directory, quizId).createNewFile()
    }
}
