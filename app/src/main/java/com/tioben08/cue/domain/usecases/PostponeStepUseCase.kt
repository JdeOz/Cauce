package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.PostponeOption
import com.tioben08.cue.domain.scheduling.PostponedRingScheduler
import javax.inject.Inject

/**
 * Pospone el paso actual por [PostponeOption.delta]. Feature 003 endurece la
 * regla: el ViewModel debe validar que el paso aún no haya sido pospuesto
 * (vía `currentStepPostponeOffset == 0`) antes de invocar este use case.
 *
 * Tras desplazar `startedAt` en DB, programa un re-cue para que la alarma
 * vuelva a sonar a los `delta` min (FR-014 update). Si el usuario completa
 * o salta el paso antes, el `PostponedRingWorker` detecta el cambio y no
 * hace nada al disparar.
 */
class PostponeStepUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
    private val postponedRingScheduler: PostponedRingScheduler,
) {
    suspend fun execute(executionId: ExecutionId, option: PostponeOption) {
        executionRepository.postponeStep(executionId, option)
        val active = executionRepository.getActiveExecution() ?: return
        postponedRingScheduler.schedule(
            routineId = active.routine.id,
            executionId = executionId,
            after = option.delta,
        )
    }
}
