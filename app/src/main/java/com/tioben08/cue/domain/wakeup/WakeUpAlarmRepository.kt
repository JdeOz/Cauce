package com.tioben08.cue.domain.wakeup

import kotlinx.coroutines.flow.Flow

/**
 * Repositorio del despertador (single-instance, id=1L). Persiste en Room.
 *
 * `upsert` enforza la invariante: solo se permite UN despertador. Si llega
 * un `WakeUpAlarm` con id != DEFAULT, lanza.
 */
interface WakeUpAlarmRepository {
    /** Flow del despertador actual. Emite siempre (default desactivado si no hay config). */
    fun observe(): Flow<WakeUpAlarm>

    /** Lectura puntual. */
    suspend fun get(): WakeUpAlarm

    /** Inserta o actualiza el despertador único. */
    suspend fun upsert(alarm: WakeUpAlarm)

    /** Equivalente a upsert con isEnabled=false + qrPayload=null. */
    suspend fun disable()
}
