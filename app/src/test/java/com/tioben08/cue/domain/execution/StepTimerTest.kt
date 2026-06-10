package com.tioben08.cue.domain.execution

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class StepTimerTest {

    private val startedAt = Instant.ofEpochMilli(1_000_000_000L)
    private val fiveMinutes = Duration.ofMinutes(5)

    @Test fun `at start, remaining is full duration and not expired`() {
        val snap = computeStepTimer(fiveMinutes, startedAt, now = startedAt)
        assertEquals(fiveMinutes, snap.remaining)
        assertFalse(snap.isExpired)
    }

    @Test fun `halfway, remaining is half and not expired`() {
        val now = startedAt.plus(Duration.ofMinutes(2).plusSeconds(30))
        val snap = computeStepTimer(fiveMinutes, startedAt, now)
        assertEquals(Duration.ofMinutes(2).plusSeconds(30), snap.remaining)
        assertFalse(snap.isExpired)
    }

    @Test fun `at exact end, remaining is zero and expired`() {
        val now = startedAt.plus(fiveMinutes)
        val snap = computeStepTimer(fiveMinutes, startedAt, now)
        assertEquals(Duration.ZERO, snap.remaining)
        assertTrue(snap.isExpired)
    }

    @Test fun `past the end, remaining stays zero and stays expired (no negative)`() {
        val now = startedAt.plus(fiveMinutes).plus(Duration.ofMinutes(10))
        val snap = computeStepTimer(fiveMinutes, startedAt, now)
        assertEquals(Duration.ZERO, snap.remaining)
        assertTrue(snap.isExpired)
    }

    @Test fun `zero-duration step is immediately expired`() {
        val snap = computeStepTimer(Duration.ZERO, startedAt, now = startedAt)
        assertEquals(Duration.ZERO, snap.remaining)
        assertTrue(snap.isExpired)
    }
}
