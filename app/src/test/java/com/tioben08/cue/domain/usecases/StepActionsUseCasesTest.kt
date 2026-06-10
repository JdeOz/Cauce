package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.PostponeOption
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Tests de los UseCases de acciones sobre el paso actual.
 *
 * Como cada UseCase aquí es un pass-through fino (delega al repository),
 * verificamos contractualmente: cada UseCase delega exactamente al método
 * correspondiente del repository.
 */
class StepActionsUseCasesTest {

    private val repo = mockk<ExecutionRepository>(relaxed = true)
    private val executionId = ExecutionId(42L)

    @Test fun `advance delegates to repository advanceStep`() = runTest {
        val useCase = AdvanceStepUseCase(repo)
        useCase.execute(executionId)
        coVerify(exactly = 1) { repo.advanceStep(executionId) }
    }

    @Test fun `skip delegates to repository skipStep`() = runTest {
        val useCase = SkipStepUseCase(repo)
        useCase.execute(executionId)
        coVerify(exactly = 1) { repo.skipStep(executionId) }
    }

    @Test fun `postpone delegates with the chosen option`() = runTest {
        val useCase = PostponeStepUseCase(repo)
        useCase.execute(executionId, PostponeOption.FiveMin)
        coVerify(exactly = 1) { repo.postponeStep(executionId, PostponeOption.FiveMin) }
    }

    @Test fun `postpone with TenMin delegates with TenMin option`() = runTest {
        val useCase = PostponeStepUseCase(repo)
        useCase.execute(executionId, PostponeOption.TenMin)
        coVerify(exactly = 1) { repo.postponeStep(executionId, PostponeOption.TenMin) }
    }

    @Test fun `abandon delegates to repository abandonExecution`() = runTest {
        val useCase = AbandonRoutineUseCase(repo)
        useCase.execute(executionId)
        coVerify(exactly = 1) { repo.abandonExecution(executionId) }
    }
}
