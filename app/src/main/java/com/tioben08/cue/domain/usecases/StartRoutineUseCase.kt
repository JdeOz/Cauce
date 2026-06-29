package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.scheduling.StaleRoutineMonitor
import java.time.Instant
import javax.inject.Inject

/**
 * Inicia el flujo de una rutina cuando dispara su alarma.
 *
 * Si NO hay otra rutina `Running` actualmente: crea la ejecución en estado
 * `Running` con su primer paso ya iniciado, y retorna `Started(executionId)`.
 *
 * Si SÍ hay otra `Running`: crea esta en `WaitingTurn` y retorna
 * `Waiting(executionId)`. El handover real se gestiona cuando la rutina
 * bloqueante termina (ver `CompleteRoutineUseCase` y `AbandonRoutineUseCase`).
 *
 * El timeout de 30 min de la WaitingTurn (FR-024) se programa por separado
 * en US3 / Polish con `OverlapTimeoutWorker`.
 */
class StartRoutineUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
    private val clock: ClockProvider,
    private val staleRoutineMonitor: StaleRoutineMonitor,
) {
    suspend fun execute(routineId: RoutineId, triggeredAt: Instant = clock.now()): Outcome {
        val active = executionRepository.getActiveExecution()
        return if (active == null) {
            val id = executionRepository.startExecution(routineId, triggeredAt)
            // Feature 003 fix: vigila que la rutina no quede Running > 60 min.
            staleRoutineMonitor.start(id, triggeredAt)
            Outcome.Started(id)
        } else {
            val id = executionRepository.startWaitingExecution(routineId, triggeredAt)
            Outcome.Waiting(id)
        }
    }

    sealed interface Outcome {
        data class Started(val executionId: ExecutionId) : Outcome
        data class Waiting(val executionId: ExecutionId) : Outcome
    }
}
