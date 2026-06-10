package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ToggleRoutineEnabledUseCaseTest {

    private val routineId = RoutineId(2L)

    @Test fun `toggling on persists then reprograms`() = runTest {
        val repo = mockk<RoutineRepository>(relaxed = true)
        val reprogram = mockk<ReprogramAllAlarmsUseCase>(relaxed = true)

        ToggleRoutineEnabledUseCase(repo, reprogram).execute(routineId, enabled = true)

        coVerify(exactly = 1) { repo.setEnabled(routineId, true) }
        coVerify(exactly = 1) { reprogram.execute() }
    }

    @Test fun `setEnabled is called before reprogramming alarms`() = runTest {
        val repo = mockk<RoutineRepository>(relaxed = true)
        val reprogram = mockk<ReprogramAllAlarmsUseCase>(relaxed = true)

        ToggleRoutineEnabledUseCase(repo, reprogram).execute(routineId, enabled = false)

        coVerifyOrder {
            repo.setEnabled(routineId, false)
            reprogram.execute()
        }
    }
}
