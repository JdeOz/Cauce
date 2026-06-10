package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import javax.inject.Inject

/**
 * Marca una ejecución que estaba en WaitingTurn como Lost (FR-024) cuando
 * la rutina anterior no se cerró en 30 min. Reprograma para mañana al
 * orquestar el side effect.
 *
 * Side effects externos (notif silenciosa "no entró hoy", reprograma alarmas)
 * los maneja el caller (OverlapTimeoutWorker) — el UseCase solo cierra el
 * state machine.
 */
class LoseRoutineByOverlapUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    suspend fun execute(executionId: ExecutionId) {
        executionRepository.loseExecutionByOverlap(executionId)
    }
}
