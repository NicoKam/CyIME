package com.kingzcheung.xime.platform

import org.junit.Assert.*
import org.junit.Test

class LegacyClipboardClockTest {
    @Test fun passiveRereadsAndDuplicateNotificationsDoNotRefreshExpiry() {
        val clock = LegacyClipboardClock()
        val digest = byteArrayOf(1)
        assertEquals(1000L, clock.timestamp(digest, newCopy = true, now = 1000))
        assertEquals(1000L, clock.timestamp(byteArrayOf(1), newCopy = false, now = 10000))
        assertEquals(1000L, clock.timestamp(byteArrayOf(1), newCopy = true, now = 20000))
    }

    @Test fun restartDoesNotTreatAnUnknownOldCopyAsFresh() {
        val before = LegacyClipboardClock()
        val digest = byteArrayOf(2)
        assertEquals(1000L, before.timestamp(digest, newCopy = true, now = 1000))
        val restarted = LegacyClipboardClock()
        assertEquals(0L, restarted.timestamp(digest, newCopy = false, now = 100000))
        assertEquals(100001L, restarted.timestamp(byteArrayOf(3), newCopy = true, now = 100001))
    }

    @Test fun syncedWritesEstablishOneTimeButUnknownPassiveChangesDoNot() {
        val clock = LegacyClipboardClock()
        assertEquals(0L, clock.timestamp(byteArrayOf(4), newCopy = false, now = 1000))
        assertEquals(1200L, clock.timestamp(byteArrayOf(4), newCopy = true, now = 1200))
        assertEquals(1200L, clock.timestamp(byteArrayOf(4), newCopy = false, now = 5000))
        assertEquals(0L, clock.timestamp(byteArrayOf(5), newCopy = false, now = 6000))
    }
}
