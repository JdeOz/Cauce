package com.tioben08.cue.domain.scheduling

import com.tioben08.cue.domain.routine.Routine

/**
 * Programa las alarmas exactas y los pre-avisos de las rutinas activadas.
 *
 * El contrato es declarativo: dada una lista de rutinas activas,
 * `scheduleAll(routines)` se encarga de cancelar todas las alarmas previas
 * y programar las nuevas. Esto evita drift cuando el usuario hace toggles.
 *
 * La impl Android usa `AlarmManager.setAlarmClock` (ADR-001).
 */
interface RoutineScheduler {
    /** Cancela todas las alarmas en vuelo y programa las de las rutinas activadas. */
    fun scheduleAll(routines: List<Routine>)

    /** Cancela todas las alarmas (trigger + prewarning) sin reprogramar. */
    fun cancelAll(routines: List<Routine>)
}
