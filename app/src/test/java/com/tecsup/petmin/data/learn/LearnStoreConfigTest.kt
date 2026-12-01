package com.tecsup.petmin.data.learn

import org.junit.Assert.*
import org.junit.Test

class LearnStoreConfigTest {
    @Test fun acceptsHttpsAndLocalDebugConnections() {
        assertEquals("https://learn.example.test", LearnStoreConfig.normalize(" https://learn.example.test/ ", false))
        assertEquals(LearnStoreConfig.USB, LearnStoreConfig.normalize(LearnStoreConfig.USB, true))
        assertEquals(LearnStoreConfig.EMULATOR, LearnStoreConfig.normalize(LearnStoreConfig.EMULATOR, true))
    }
    @Test fun rejectsCredentialsAndCleartextAcrossTheNetwork() {
        listOf("http://192.168.1.20:8080", "https://user:secret@learn.example.test", "https://learn.example.test/private", "https://learn.example.test?token=secret").forEach {
            assertThrows(IllegalArgumentException::class.java) { LearnStoreConfig.normalize(it, true) }
        }
        assertThrows(IllegalArgumentException::class.java) { LearnStoreConfig.normalize(LearnStoreConfig.USB, false) }
    }
}
