package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import javax.inject.Inject

/**
 * Feature 003 US2 — Asocia un QR (payload) a una rutina y activa el flag
 * `requiresQr` atómicamente. Reemplaza cualquier QR previo de la misma rutina.
 *
 * @throws IllegalArgumentException si [payload] es vacío.
 */
class RegisterQrForRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend fun execute(routineId: RoutineId, payload: String) {
        require(payload.isNotEmpty()) { "payload no puede ser vacío" }
        routineRepository.setQrRequirement(
            id = routineId,
            requiresQr = true,
            qrPayload = payload,
        )
    }
}
