package com.tioben08.cue.domain.usecases

import javax.inject.Inject

/**
 * Función pura. Compara el contenido decodificado de un QR contra el
 * registrado para la rutina mediante igualdad exact-match estricta.
 *
 * Decisión (FR-010 + Asunción 5): no normaliza espacios, capitalización,
 * encoding. Si el usuario registró el QR con espacios accidentales al final,
 * debe escanearse igual. Normalizar invitaría a fragilidad silenciosa.
 */
class ValidateQrAttemptUseCase @Inject constructor() {
    fun execute(scanned: String, expected: String): Boolean = scanned == expected
}
