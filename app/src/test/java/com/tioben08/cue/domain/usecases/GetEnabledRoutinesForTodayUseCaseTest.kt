package com.tioben08.cue.domain.usecases

import app.cash.turbine.test
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.routine.RoutineWithEnabled
import com.tioben08.cue.domain.routine.TimeOfDay
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class GetEnabledRoutinesForTodayUseCaseTest {

    private fun routine(id: Long, hour: Int, name: String = "R$id"): Routine = Routine(
        id = RoutineId(id),
        name = name,
        triggerTime = TimeOfDay(hour, 0),
        hasPrewarning = false,
        prewarningOffset = Duration.ofMinutes(10),
        orderInDay = id.toInt(),
        steps = emptyList(),
    )

    private fun clockAt(instant: String) = object : ClockProvider {
        override fun now(): Instant = Instant.parse(instant)
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
    }

    @Test fun `only enabled routines included, sorted by hour, with now computed`() = runTest {
        val r1 = routine(1, 8, "Matutina")
        val r2 = routine(2, 13, "Mediodía")
        val r3 = routine(3, 21, "Cena")
        val repo = mockk<RoutineRepository>()
        every { repo.observeAllRoutines() } returns MutableStateFlow(
            listOf(
                RoutineWithEnabled(r3, true),
                RoutineWithEnabled(r1, true),
                RoutineWithEnabled(r2, false), // desactivada
            )
        )

        GetEnabledRoutinesForTodayUseCase(repo, clockAt("2026-06-10T10:30:00Z")).observe().test {
            val snap = awaitItem()
            assertEquals(listOf(r1, r3), snap.routines)
            assertEquals(10 * 60 + 30, snap.nowMinutesFromMidnight)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `empty list when no routine is enabled`() = runTest {
        val repo = mockk<RoutineRepository>()
        every { repo.observeAllRoutines() } returns MutableStateFlow(
            listOf(RoutineWithEnabled(routine(1, 8), false))
        )

        GetEnabledRoutinesForTodayUseCase(repo, clockAt("2026-06-10T10:30:00Z")).observe().test {
            assertEquals(emptyList<Routine>(), awaitItem().routines)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
