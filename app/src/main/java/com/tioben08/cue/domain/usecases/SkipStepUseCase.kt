package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import javax.inject.Inject

/**
 * Salta el paso actual (botón "Saltar paso").
 *
 * Si el paso es opcional, se registra como `NotApplicable`; si no, como `Skipped`.
 * En ambos casos avanza al siguiente paso o transiciona a `Completed` si era el último.
 */
class SkipStepUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    suspend fun execute(executionId: ExecutionId) {
        executionRepository.skipStep(executionId)
    }
}
