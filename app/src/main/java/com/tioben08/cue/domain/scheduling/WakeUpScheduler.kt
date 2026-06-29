package com.tioben08.cue.domain.scheduling

import com.tioben08.cue.domain.wakeup.WakeUpAlarm

/**
 * Programa las DOS etapas del despertador (feature 004).
 *
 * Atómico: `scheduleAlarm` siempre cancela las dos previas antes de
 * programar las nuevas. Si `isEnabled = false`, `scheduleAlarm` solo
 * cancela y no programa nada (equivalente a llamar `cancelAlarm`).
 *
 * Cumple Constitución III: solo `setAlarmClock` (ADR-001).
 *
 * Pure interface — sin imports Android.
 */
interface WakeUpScheduler {
    /** Cancela ambas etapas previas y programa las nuevas si `alarm.isEnabled`. */
    fun scheduleAlarm(alarm: WakeUpAlarm)

    /** Cancela ambas etapas. Idempotente. */
    fun cancelAlarm()
}
