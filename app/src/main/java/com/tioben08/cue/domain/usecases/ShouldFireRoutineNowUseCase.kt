package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Decide si una rutina cuyo disparo programado era `scheduledFor` debe disparar
 * "ahora" o ya se considera perdida.
 *
 * Ventana de tolerancia: **15 min** desde la hora programada (FR-021a, ADR-016).
 * Si `now - scheduledFor > 15 min`, la rutina se considera perdida ese día.
 *
 * Si `now < scheduledFor` (alarma programada para el futuro), siempre dispara.
 */
class ShouldFireRoutineNowUseCase @Inject constructor(
    private val clock: ClockProvider,
) {
    fun execute(scheduledFor: Instant, now: Instant = clock.now()): Boolean {
        val delta = Duration.between(scheduledFor, now)
        if (delta.isNegative) return true // todavía no es la hora
        return delta <= TOLERANCE
    }

    companion object {
        val TOLERANCE: Duration = Duration.ofMinutes(15)
    }
}
