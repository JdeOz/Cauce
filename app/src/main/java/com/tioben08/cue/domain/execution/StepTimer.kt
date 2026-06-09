package com.tioben08.cue.domain.execution

import java.time.Duration
import java.time.Instant

/**
 * Cálculo puro del estado del timer de un paso (sin Android, sin coroutines).
 *
 * El timer cuenta tiempo del reloj (wall-time real, ADR-015): se persiste
 * `startedAt` y la UI calcula `remaining` contra `now`. Background, kill, reboot
 * y cambios de pantalla no afectan el cálculo — solo el reloj del sistema.
 *
 * Cuando el `remaining` llega a cero, se queda en `Duration.ZERO` y
 * `isExpired = true`; **no** se pasa a negativos y **no** se avanza el paso
 * automáticamente.
 *
 * Esta función es la única fuente de verdad para "cuánto queda" — tanto la
 * pantalla como la notificación persistente la consumen y nunca pueden divergir.
 */
fun computeStepTimer(
    stepDuration: Duration,
    startedAt: Instant,
    now: Instant,
): StepTimerSnapshot {
    val elapsed = Duration.between(startedAt, now)
    val remaining = stepDuration.minus(elapsed)
    val clamped = if (remaining.isNegative) Duration.ZERO else remaining
    return StepTimerSnapshot(
        remaining = clamped,
        isExpired = clamped.isZero,
    )
}

data class StepTimerSnapshot(
    val remaining: Duration,
    val isExpired: Boolean,
)
