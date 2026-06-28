package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MarkEmergencyDismissUseCaseTest {

    @Test fun `delega al repository con executionId correcto`() = runTest {
        val repo: ExecutionRepository = mockk(relaxed = true)
        val useCase = MarkEmergencyDismissUseCase(repo)
        val id = ExecutionId(42L)

        useCase.execute(id)

        coVerify(exactly = 1) { repo.markEmergencyDismiss(id) }
    }
}
