package com.tecsup.petmin.data.learn

import org.junit.Assert.*
import org.junit.Test

class LearnStoreConfigTest {
    @Test fun migratesPreviousUsbAndEmulatorDefaultsToThePublicServer() {
        listOf(null, LearnStoreConfig.USB, LearnStoreConfig.EMULATOR, LearnStoreConfig.USB + "/").forEach {
            assertEquals(LearnStoreConfig.SERVER, LearnStoreConfig.migrateLocalDefault(it))
        }
        assertEquals("https://school.example.test", LearnStoreConfig.migrateLocalDefault("https://school.example.test"))
        assertEquals(LearnStoreConfig.SERVER, LearnStoreConfig.normalize(LearnStoreConfig.SERVER, false))
    }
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
