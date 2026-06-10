package com.tioben08.cue.domain.usecases

import app.cash.turbine.test
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import com.tioben08.cue.domain.execution.ExecutionRepository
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
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class GetNowStateUseCaseTest {

    private fun routine(id: Long, hour: Int, minute: Int, name: String = "R$id", orderInDay: Int = id.toInt()): Routine =
        Routine(
            id = RoutineId(id),
            name = name,
            triggerTime = TimeOfDay(hour, minute),
            hasPrewarning = false,
            prewarningOffset = Duration.ofMinutes(10),
            orderInDay = orderInDay,
            steps = emptyList(),
        )

    private fun fakeClock(instant: Instant) = object : ClockProvider {
        override fun now(): Instant = instant
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
    }

    @Test fun `active execution emits RoutineActive`() = runTest {
        val routineRepo = mockk<RoutineRepository>()
        val execRepo = mockk<ExecutionRepository>()
        val routines = listOf(RoutineWithEnabled(routine(1, 8, 0), isEnabled = true))
        val snapshot = mockk<ActiveExecutionSnapshot>()
        every { routineRepo.observeAllRoutines() } returns MutableStateFlow(routines)
        every { execRepo.observeActiveExecution() } returns MutableStateFlow(snapshot)

        GetNowStateUseCase(routineRepo, execRepo, fakeClock(Instant.parse("2026-06-10T07:30:00Z"))).observe().test {
            val state = awaitItem()
            assertTrue(state is NowState.RoutineActive)
            assertEquals(snapshot, (state as NowState.RoutineActive).snapshot)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `no enabled routines emits NoEnabledRoutines`() = runTest {
        val routineRepo = mockk<RoutineRepository>()
        val execRepo = mockk<ExecutionRepository>()
        val routines = listOf(
            RoutineWithEnabled(routine(1, 8, 0), isEnabled = false),
            RoutineWithEnabled(routine(2, 13, 0), isEnabled = false),
        )
        every { routineRepo.observeAllRoutines() } returns MutableStateFlow(routines)
        every { execRepo.observeActiveExecution() } returns MutableStateFlow(null)

        GetNowStateUseCase(routineRepo, execRepo, fakeClock(Instant.parse("2026-06-10T07:30:00Z"))).observe().test {
            assertEquals(NowState.NoEnabledRoutines, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `morning before first routine emits FreeTime with upcoming list`() = runTest {
        val routineRepo = mockk<RoutineRepository>()
        val execRepo = mockk<ExecutionRepository>()
        val r1 = routine(1, 8, 0, "Matutina", orderInDay = 1)
        val r2 = routine(2, 13, 0, "Mediodía", orderInDay = 2)
        val r3 = routine(3, 17, 30, "Caminata", orderInDay = 3)
        val routines = listOf(
            RoutineWithEnabled(r1, true),
            RoutineWithEnabled(r2, true),
            RoutineWithEnabled(r3, true),
        )
        every { routineRepo.observeAllRoutines() } returns MutableStateFlow(routines)
        every { execRepo.observeActiveExecution() } returns MutableStateFlow(null)

        GetNowStateUseCase(routineRepo, execRepo, fakeClock(Instant.parse("2026-06-10T07:30:00Z"))).observe().test {
            val state = awaitItem() as NowState.FreeTime
            assertEquals(listOf(r1, r2, r3), state.upcomingToday)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `between routines, upcoming list excludes past ones`() = runTest {
        val routineRepo = mockk<RoutineRepository>()
        val execRepo = mockk<ExecutionRepository>()
        val r1 = routine(1, 8, 0, "Matutina", orderInDay = 1)
        val r2 = routine(2, 13, 0, "Mediodía", orderInDay = 2)
        val r3 = routine(3, 17, 30, "Caminata", orderInDay = 3)
        every { routineRepo.observeAllRoutines() } returns MutableStateFlow(
            listOf(RoutineWithEnabled(r1, true), RoutineWithEnabled(r2, true), RoutineWithEnabled(r3, true))
        )
        every { execRepo.observeActiveExecution() } returns MutableStateFlow(null)

        // 10:30 → matutina ya pasó.
        GetNowStateUseCase(routineRepo, execRepo, fakeClock(Instant.parse("2026-06-10T10:30:00Z"))).observe().test {
            val state = awaitItem() as NowState.FreeTime
            assertEquals(listOf(r2, r3), state.upcomingToday)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `after last enabled routine, emits DayComplete with tomorrow's first`() = runTest {
        val routineRepo = mockk<RoutineRepository>()
        val execRepo = mockk<ExecutionRepository>()
        val r1 = routine(1, 8, 0, "Matutina", orderInDay = 1)
        val r2 = routine(2, 13, 0, "Mediodía", orderInDay = 2)
        every { routineRepo.observeAllRoutines() } returns MutableStateFlow(
            listOf(RoutineWithEnabled(r1, true), RoutineWithEnabled(r2, true))
        )
        every { execRepo.observeActiveExecution() } returns MutableStateFlow(null)

        // 23:50 → todas ya pasaron, próxima es la primera del día siguiente (r1).
        GetNowStateUseCase(routineRepo, execRepo, fakeClock(Instant.parse("2026-06-10T23:50:00Z"))).observe().test {
            val state = awaitItem() as NowState.DayComplete
            assertEquals(r1, state.nextTomorrow)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
