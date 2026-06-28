package com.tioben08.cue.domain.execution

import com.tioben08.cue.domain.routine.RoutineId
import java.time.Instant
import java.time.LocalDate

/**
 * Una ejecución concreta de una rutina en un día. El "estado vivo" de
 * "hoy estoy en la matutina, paso 6 de 12".
 *
 * Hay como mucho **una** ejecución en `Running` simultáneamente. Hay como mucho
 * **una** en `WaitingTurn`. Estas invariantes están enforced en
 * `ExecutionRepository`.
 *
 * `currentStepOrder` es no-null IFF `state == Running`. En todos los demás
 * estados está a null.
 *
 * Los timestamps específicos (`completedAt`, `abandonedAt`, `lostAt`) son
 * no-null solo cuando el estado correspondiente está activo, para diagnóstico
 * y resumen de fin de rutina. `triggeredAt` puede ser null si la ejecución
 * todavía está `Pending`.
 */
data class RoutineExecution(
    val id: ExecutionId,
    val routineId: RoutineId,
    val scheduledForDay: LocalDate,
    val triggeredAt: Instant?,
    val state: ExecutionState,
    val currentStepOrder: Int?,
    val waitingSince: Instant?,
    val completedAt: Instant?,
    val abandonedAt: Instant?,
    val lostAt: Instant?,
    /**
     * True si el usuario apagó el cue invocando el botón de emergencia "No
     * puedo escanear" tras 60s sin escaneo exitoso (feature 003 FR-018).
     * Útil para historial / SC-003 sin tooling de stats hoy.
     */
    val emergencyDismiss: Boolean = false,
)
