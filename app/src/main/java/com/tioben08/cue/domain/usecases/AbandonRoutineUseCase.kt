package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import javax.inject.Inject

/**
 * Marca la ejecución como `Abandoned` (timeout 2h sin completarse, FR-020).
 *
 * Caller: el `AlarmRingService` cuando detecta que han pasado >2h desde el
 * disparo sin que el usuario complete la rutina. También cuando `BootCompletedReceiver`
 * encuentra una `Running` con `now - triggeredAt > 2h` post-reboot.
 */
class AbandonRoutineUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    suspend fun execute(executionId: ExecutionId) {
        executionRepository.abandonExecution(executionId)
    }
}
