package com.tecsup.petmin.data.ollama

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OllamaConfigTest {
    @Test
    fun normalizesServerUrlWithoutTrailingSlash() {
        assertEquals(
            "http://192.168.1.20:11434",
            OllamaConfig.normalizeBaseUrl(" http://192.168.1.20:11434/ ")
        )
    }

    @Test
    fun rejectsUnsupportedOrPathBasedUrls() {
        listOf(
            "",
            "ftp://192.168.1.20:11434",
            "http://192.168.1.20:11434/api",
            "http://user:password@192.168.1.20:11434",
            "http://192.168.1.20:11434?token=x"
        ).forEach { value ->
            assertThrows(IllegalArgumentException::class.java) {
                OllamaConfig.normalizeBaseUrl(value)
            }
        }
    }
}
