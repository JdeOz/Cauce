package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import javax.inject.Inject

/**
 * Avanza al siguiente paso de la rutina activa (botón "Ya lo hice").
 *
 * Si el paso actual era el último, la ejecución transiciona a `Completed`
 * y `CompleteRoutineUseCase` se ejecuta en el flujo de notif/Activity.
 *
 * El handover a una rutina en `WaitingTurn` lo orquesta `CompleteRoutineUseCase`
 * separado.
 */
class AdvanceStepUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    suspend fun execute(executionId: ExecutionId) {
        executionRepository.advanceStep(executionId)
    }
}
