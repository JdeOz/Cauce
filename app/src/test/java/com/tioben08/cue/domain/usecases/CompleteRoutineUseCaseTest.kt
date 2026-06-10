package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.ExecutionState
import com.tioben08.cue.domain.execution.RoutineExecution
import com.tioben08.cue.domain.routine.RoutineId
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CompleteRoutineUseCaseTest {

    private val now: Instant = Instant.parse("2026-06-10T09:00:00Z")
    private val clock = object : ClockProvider {
        override fun now(): Instant = now
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
    }

    @Test fun `no waiting routine returns null and does not promote`() = runTest {
        val repo = mockk<ExecutionRepository>(relaxed = true)
        coEvery { repo.getWaitingExecution() } returns null

        val handover = CompleteRoutineUseCase(repo, clock).dispatchHandover()

        assertNull(handover)
        coVerify(exactly = 0) { repo.promoteWaitingToRunning(any(), any()) }
    }

    @Test fun `waiting routine present promotes it to running and returns handover`() = runTest {
        val waitingId = ExecutionId(99L)
        val routineId = RoutineId(2L)
        val waiting = RoutineExecution(
            id = waitingId,
            routineId = routineId,
            scheduledForDay = LocalDate.parse("2026-06-10"),
            triggeredAt = null,
            state = ExecutionState.WaitingTurn,
            currentStepOrder = null,
            waitingSince = now,
            completedAt = null,
            abandonedAt = null,
            lostAt = null,
        )
        val repo = mockk<ExecutionRepository>(relaxed = true)
        coEvery { repo.getWaitingExecution() } returns waiting

        val handover = CompleteRoutineUseCase(repo, clock).dispatchHandover()

        assertNotNull(handover)
        assertEquals(waitingId, handover!!.executionId)
        assertEquals(routineId, handover.routineId)
        coVerify(exactly = 1) { repo.promoteWaitingToRunning(waitingId, now) }
    }
}
