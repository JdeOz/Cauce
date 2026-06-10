package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class ShouldFireRoutineNowUseCaseTest {

    private val scheduledFor: Instant = Instant.parse("2026-06-10T08:00:00Z")

    @Test fun `now == scheduled fires`() {
        val useCase = ShouldFireRoutineNowUseCase(FakeClock(scheduledFor))
        assertTrue(useCase.execute(scheduledFor))
    }

    @Test fun `now before scheduled (future alarm) fires`() {
        val useCase = ShouldFireRoutineNowUseCase(FakeClock(scheduledFor.minus(Duration.ofMinutes(5))))
        assertTrue(useCase.execute(scheduledFor))
    }

    @Test fun `now within 15min tolerance fires`() {
        val now = scheduledFor.plus(Duration.ofMinutes(14).plusSeconds(59))
        assertTrue(ShouldFireRoutineNowUseCase(FakeClock(now)).execute(scheduledFor, now))
    }

    @Test fun `now exactly 15min after fires (boundary inclusive)`() {
        val now = scheduledFor.plus(Duration.ofMinutes(15))
        assertTrue(ShouldFireRoutineNowUseCase(FakeClock(now)).execute(scheduledFor, now))
    }

    @Test fun `now 15min and 1s after does not fire`() {
        val now = scheduledFor.plus(Duration.ofMinutes(15).plusSeconds(1))
        assertFalse(ShouldFireRoutineNowUseCase(FakeClock(now)).execute(scheduledFor, now))
    }

    @Test fun `now 1h after does not fire`() {
        val now = scheduledFor.plus(Duration.ofHours(1))
        assertFalse(ShouldFireRoutineNowUseCase(FakeClock(now)).execute(scheduledFor, now))
    }

    private class FakeClock(private val instant: Instant) : ClockProvider {
        override fun now(): Instant = instant
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
    }
}
