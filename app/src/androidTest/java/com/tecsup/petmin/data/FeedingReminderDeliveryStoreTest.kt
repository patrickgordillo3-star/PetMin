package com.tecsup.petmin.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class FeedingReminderDeliveryStoreTest {
    private val context = object : ContextWrapper(ApplicationProvider.getApplicationContext<Context>()) {
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            super.getSharedPreferences("test_$name", mode)
    }

    @Before fun clearBefore() { clear() }
    @After fun clearAfter() { clear() }
    private fun clear() {
        listOf("signed_out", "test-A", "test-B").map {
            if (it == "signed_out") it else com.tecsup.petmin.data.auth.AccountStorageNames.key(it)
        }.forEach { suffix ->
            context.getSharedPreferences("petmin_reminder_deliveries_$suffix", Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test fun differentAccountsDoNotConsumeEachOthersNotification() {
        val first = FeedingReminderDeliveryStore(context, "test-A")
        val second = FeedingReminderDeliveryStore(context, "test-B")
        assertTrue(first.deliverOnce(1, 1_000) {})
        assertNull(second.lastNotifiedAt(1))
        assertTrue(second.deliverOnce(1, 1_000) {})
        assertFalse(first.deliverOnce(1, 1_000) {})
    }

    @Test fun deliverySurvivesStoreRecreationWithoutAlertingAgain() {
        var delivered = 0
        assertTrue(FeedingReminderDeliveryStore(context).deliverOnce(1, 1_000) { delivered++ })
        val reopened = FeedingReminderDeliveryStore(context)
        assertEquals(1_000L, reopened.lastNotifiedAt(1))
        assertFalse(reopened.deliverOnce(1, 1_000) { delivered++ })
        assertEquals(1, delivered)
    }

    @Test fun schedulesAndNewOccurrenceTimesGetIndependentNotices() {
        val store = FeedingReminderDeliveryStore(context)
        assertTrue(store.deliverOnce(1, 1_000) {})
        assertTrue(store.deliverOnce(2, 1_000) {})
        assertTrue(store.deliverOnce(1, 2_000) {})
        assertEquals(2_000L, store.lastNotifiedAt(1))
        assertEquals(1_000L, store.lastNotifiedAt(2))
    }

    @Test fun failedNotificationDoesNotConsumeTheNotice() {
        val store = FeedingReminderDeliveryStore(context)
        assertThrows(IllegalStateException::class.java) {
            store.deliverOnce(1, 1_000) { error("Notification failed in test") }
        }
        assertNull(store.lastNotifiedAt(1))
        assertTrue(store.deliverOnce(1, 1_000) {})
    }

    @Test fun concurrentReceiversDeliverOnlyOnce() = runBlocking {
        val deliveries = (1..8).map {
            async(Dispatchers.IO) { FeedingReminderDeliveryStore(context).deliverOnce(1, 1_000) {} }
        }
        assertEquals(1, deliveries.count { it.await() })
    }
}
