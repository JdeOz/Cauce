package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import javax.inject.Inject

/**
 * Feature 003 US2 — Desactiva el requerimiento de QR de una rutina y nullifica
 * el payload (limpieza implícita por invariante).
 */
class RemoveQrFromRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend fun execute(routineId: RoutineId) {
        routineRepository.setQrRequirement(
            id = routineId,
            requiresQr = false,
            qrPayload = null,
        )
    }
}
