package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class LoseRoutineByOverlapUseCaseTest {

    @Test fun `execute delegates loseExecutionByOverlap`() = runTest {
        val repo = mockk<ExecutionRepository>(relaxed = true)
        val id = ExecutionId(42L)
        LoseRoutineByOverlapUseCase(repo).execute(id)
        coVerify(exactly = 1) { repo.loseExecutionByOverlap(id) }
    }
}
