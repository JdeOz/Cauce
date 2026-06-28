package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RemoveQrFromRoutineUseCaseTest {

    @Test fun `delega al repo con requiresQr=false y payload null`() = runTest {
        val repo: RoutineRepository = mockk(relaxed = true)
        val useCase = RemoveQrFromRoutineUseCase(repo)
        val id = RoutineId(7L)

        useCase.execute(id)

        coVerify(exactly = 1) {
            repo.setQrRequirement(id = id, requiresQr = false, qrPayload = null)
        }
    }
}
