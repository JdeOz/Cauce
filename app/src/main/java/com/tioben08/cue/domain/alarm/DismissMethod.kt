package com.tioben08.cue.domain.alarm

import kotlinx.serialization.Serializable

@Serializable
sealed interface DismissMethod {

    @Serializable
    data object ButtonTap : DismissMethod

    /**
     * Apaga el cue solo cuando el usuario escanee un QR cuyo contenido textual
     * coincida exactamente (byte-for-byte) con [expectedPayload]. Feature 003.
     *
     * @param expectedPayload contenido del QR previamente registrado para la
     *                        rutina. No vacío (validado en `init`).
     */
    @Serializable
    data class QrScan(val expectedPayload: String) : DismissMethod {
        init {
            require(expectedPayload.isNotEmpty()) {
                "expectedPayload no puede ser vacío. Si la rutina no tiene QR registrado, usar ButtonTap."
            }
        }
    }
}
