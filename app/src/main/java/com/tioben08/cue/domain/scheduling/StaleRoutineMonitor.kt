package com.tioben08.cue.domain.scheduling

import com.tioben08.cue.domain.execution.ExecutionId
import java.time.Instant

/**
 * Vigila una rutina `Running` para evitar que quede atascada bloqueando
 * las siguientes (FR-019, feature 003 update).
 *
 * Comportamiento esperado de la impl Android:
 * - A los 15/30/45 minutos sin completarse: re-cue (suena audio + full-screen
 *   relaunch via FSI) como recordatorio.
 * - A los 60 minutos sin completarse: auto-abandono (marca la ejecución como
 *   `Abandoned`), libera las siguientes rutinas del día y muestra notif
 *   informativa "Rutina marcada como incompleta".
 *
 * Pure interface, sin imports Android.
 */
interface StaleRoutineMonitor {
    /** Arranca la vigilancia tras `triggeredAt`. Idempotente: si ya está
     *  vigilando esa ejecución, no duplica. */
    fun start(executionId: ExecutionId, triggeredAt: Instant)

    /** Detiene la vigilancia (rutina completada/skipeada/abandonada). */
    fun stop(executionId: ExecutionId)
}
