package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import javax.inject.Inject

/**
 * Marca la ejecución como `Completed` (la `advanceStep` en el último paso
 * ya la mueve a Completed; este UseCase es el handover post-cierre que
 * dispatcha la siguiente rutina si hay una en `WaitingTurn`).
 *
 * Caller típico: el `AlarmRingService` cuando detecta que la ejecución
 * activa pasó a Completed, o el `RoutineCompletedScreen` al cerrarse.
 *
 * Retorna `nextExecutionId` cuando se promovió un `WaitingTurn` — caller
 * debe arrancar `AlarmRingService` con ese routineId para activar la rutina
 * que estaba esperando.
 */
class CompleteRoutineUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
    private val clock: ClockProvider,
) {
    /**
     * @return `Handover` si había una WaitingTurn (la cual ya fue promovida a Running);
     *         `null` si no había handover.
     */
    suspend fun dispatchHandover(): Handover? {
        val waiting = executionRepository.getWaitingExecution() ?: return null
        executionRepository.promoteWaitingToRunning(waiting.id, clock.now())
        return Handover(waiting.id, waiting.routineId)
    }

    data class Handover(
        val executionId: ExecutionId,
        val routineId: com.tioben08.cue.domain.routine.RoutineId,
    )
}
