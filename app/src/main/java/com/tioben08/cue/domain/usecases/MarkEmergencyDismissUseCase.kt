package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import javax.inject.Inject

/**
 * Feature 003 FR-018 — marca la ejecución activa como apagada por el botón
 * de emergencia "No puedo escanear". NO silencia el cue ni avanza el paso;
 * eso lo hace el flujo normal de dismiss inmediatamente después.
 */
class MarkEmergencyDismissUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    suspend fun execute(executionId: ExecutionId) {
        executionRepository.markEmergencyDismiss(executionId)
    }
}
