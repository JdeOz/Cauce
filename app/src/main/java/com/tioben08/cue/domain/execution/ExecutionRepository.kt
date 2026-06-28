package com.tioben08.cue.domain.execution

import com.tioben08.cue.domain.routine.RoutineId
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Repositorio del estado de ejecución del día.
 *
 * Centraliza el enforcement del state machine de [ExecutionState] —
 * transiciones inválidas lanzan `IllegalStateException`. Los UseCases
 * orquestan; el repo es la fuente de verdad mecánica.
 *
 * Invariantes (enforced):
 *  1. A lo sumo **una** ejecución en `Running` simultáneamente.
 *  2. A lo sumo **una** ejecución en `WaitingTurn`.
 *  3. `currentStepOrder` no-null IFF `state == Running`.
 *  4. Estados terminales (Completed/Abandoned/Lost) son terminales.
 *  5. `(routineId, scheduledForDay)` único — una ejecución por rutina por día.
 *
 * Ver `contracts/execution-repository.md` para detalle.
 */
interface ExecutionRepository {

    // ── Queries ───────────────────────────────────────────────────────

    /** Snapshot consolidado de la ejecución `Running` actual, o null. */
    fun observeActiveExecution(): Flow<ActiveExecutionSnapshot?>

    /** Lectura puntual del snapshot Running. */
    suspend fun getActiveExecution(): ActiveExecutionSnapshot?

    /** La ejecución en `WaitingTurn`, o null. */
    suspend fun getWaitingExecution(): RoutineExecution?

    /** Todas las ejecuciones del día calendario actual. */
    fun observeExecutionsForToday(): Flow<List<RoutineExecution>>

    // ── Comandos: lifecycle ───────────────────────────────────────────

    /** Inserta una ejecución en `Running` con su paso 1 ya iniciado. */
    suspend fun startExecution(routineId: RoutineId, triggeredAt: Instant): ExecutionId

    /** Inserta una ejecución en `WaitingTurn` cuando hay otra Running. */
    suspend fun startWaitingExecution(routineId: RoutineId, requestedAt: Instant): ExecutionId

    /** Promueve la WaitingTurn a Running (handover). */
    suspend fun promoteWaitingToRunning(executionId: ExecutionId, triggeredAt: Instant)

    /** Marca paso actual como Done y avanza. Si era el último, completa la ejecución. */
    suspend fun advanceStep(executionId: ExecutionId)

    /** Marca paso actual como Skipped (o NotApplicable si opcional) y avanza. */
    suspend fun skipStep(executionId: ExecutionId)

    /** Programa posponer +N min sobre el paso actual. */
    suspend fun postponeStep(executionId: ExecutionId, option: PostponeOption)

    /** Transición a Abandoned (timeout 2h). */
    suspend fun abandonExecution(executionId: ExecutionId)

    /** Transición a Lost (timeout 30min superposición). */
    suspend fun loseExecutionByOverlap(executionId: ExecutionId)

    /** Borra ejecuciones de días anteriores al actual. */
    suspend fun purgeOldExecutions()

    /**
     * Feature 003 FR-018 — marca la ejecución como apagada por el botón de
     * emergencia "No puedo escanear" tras 60s sin escaneo exitoso. NO cambia
     * el estado de la ejecución; eso lo hace `advanceStep` que se llama
     * inmediatamente después.
     */
    suspend fun markEmergencyDismiss(executionId: ExecutionId)
}
