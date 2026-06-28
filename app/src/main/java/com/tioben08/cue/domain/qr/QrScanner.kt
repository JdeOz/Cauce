package com.tioben08.cue.domain.qr

import kotlinx.coroutines.flow.Flow

/**
 * Wrapper de cámara + decodificación de QR. Implementación en `data/qr/`.
 *
 * El consumer recolecta el [Flow] dentro de un `LaunchedEffect`/coroutine. Al
 * cancelar, la cámara se libera automáticamente — la impl Android maneja el
 * lifecycle internamente sin exponerlo al consumer (mantiene `domain/` puro).
 *
 * Sin imports `androidx.*` ni `android.*` — Constitución II.
 */
interface QrScanner {
    /**
     * Inicia un stream continuo de detecciones de QR mientras el collector esté
     * suscrito.
     *
     * Emite:
     * - [ScanResult.Ok] por cada QR decodificado. Puede repetir el mismo
     *   payload si el QR permanece en cámara — el consumer deduplica si quiere.
     * - [ScanResult.Error] cuando hay un fallo. PERMISSION_DENIED y
     *   CAMERA_UNAVAILABLE son no-recuperables y completan el Flow.
     *   DECODE_FAILED es recuperable y el Flow sigue procesando frames.
     *
     * NO lanza excepciones de control flow.
     */
    fun observe(): Flow<ScanResult>
}
