package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

class RegisterQrForRoutineUseCaseTest {

    @Test fun `delega al repo con requiresQr=true y payload`() = runTest {
        val repo: RoutineRepository = mockk(relaxed = true)
        val useCase = RegisterQrForRoutineUseCase(repo)
        val id = RoutineId(1L)

        useCase.execute(id, "abc123")

        coVerify(exactly = 1) {
            repo.setQrRequirement(id = id, requiresQr = true, qrPayload = "abc123")
        }
    }

    @Test fun `payload vacio lanza IllegalArgumentException`() = runTest {
        val useCase = RegisterQrForRoutineUseCase(mockk(relaxed = true))
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { useCase.execute(RoutineId(1L), "") }
        }
    }
}
