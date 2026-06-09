package com.tioben08.cue.domain.routine

import java.time.Duration

/**
 * Un paso dentro de una rutina.
 *
 * `duration` puede ser `ZERO` para pasos sin duración estimada (ej. "Dormir"
 * de la rutina Nocturna).
 *
 * `isOptional == true` significa que saltar este paso se registra como
 * `StepState.NotApplicable` en lugar de `Skipped` (FR-016).
 */
data class Step(
    val id: StepId,
    val orderInRoutine: Int,
    val title: String,
    val duration: Duration,
    val isOptional: Boolean,
    val demonstrationImage: DemonstrationImage? = null,
)
