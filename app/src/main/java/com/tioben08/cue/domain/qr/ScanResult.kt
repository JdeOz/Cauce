package com.tioben08.cue.domain.qr

sealed interface ScanResult {
    data class Ok(val payload: String) : ScanResult

    data class Error(val cause: ErrorCause) : ScanResult

    enum class ErrorCause {
        /** android.permission.CAMERA revocado en runtime. */
        PERMISSION_DENIED,
        /** Hardware ocupado por otra app, sin cámara trasera, etc. */
        CAMERA_UNAVAILABLE,
        /** ML Kit retornó error procesando un frame específico (recuperable). */
        DECODE_FAILED,
    }
}
