package com.tioben08.cue.domain.routine

import java.time.Duration

/**
 * Una rutina del catálogo de Cauce (Matutina, Mediodía, Caminata, Cena, Nocturna).
 *
 * El catálogo es fijo en este MVP (ver ADR-014); los `Routine` se construyen
 * desde `RoutineEntity` + sus `StepEntity` asociados en `RoutineRepository`.
 */
data class Routine(
    val id: RoutineId,
    val name: String,
    val triggerTime: TimeOfDay,
    val hasPrewarning: Boolean,
    val prewarningOffset: Duration,
    val orderInDay: Int,
    val steps: List<Step>,
    val requiresQr: Boolean = false,
    val qrPayload: String? = null,
) {
    init {
        require(!requiresQr || !qrPayload.isNullOrEmpty()) {
            "Si requiresQr=true, qrPayload debe estar presente y no vacío (feature 003 QR dismiss)"
        }
        require(requiresQr || qrPayload == null) {
            "Si requiresQr=false, qrPayload debe ser null — limpieza implícita al desactivar el toggle"
        }
    }

    /** Duración estimada total = suma de duraciones de pasos. */
    val totalDuration: Duration get() =
        steps.fold(Duration.ZERO) { acc, step -> acc.plus(step.duration) }

    /** Útil para UI / debug. */
    val stepCount: Int get() = steps.size
}

/**
 * Wrapper de lectura que combina una rutina con su estado on/off actual.
 * Lo que la pantalla "Lista de rutinas" consume vía Flow.
 */
data class RoutineWithEnabled(
    val routine: Routine,
    val isEnabled: Boolean,
)
