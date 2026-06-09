# Contract — ExecutionRepository

**Layer**: domain/execution (interfaz) + data/execution (impl)

**Sin dependencias Android en la interfaz** (Constitution principle II).

Responsable de la persistencia del **estado de ejecución del día**: qué rutina está corriendo, en qué paso, qué se ha completado/saltado/postergado, y los timeouts (2h abandono, 30 min superposición).

## Interface

```kotlin
package com.tioben08.cue.domain.execution

interface ExecutionRepository {

    // ─── Queries ──────────────────────────────────────────

    /** La execution que está actualmente Running, si existe. */
    fun observeActiveExecution(): Flow<ActiveExecutionSnapshot?>

    /** Snapshot puntual (suspend), útil para receivers. */
    suspend fun getActiveExecution(): ActiveExecutionSnapshot?

    /** La execution en estado WaitingTurn, si existe. */
    suspend fun getWaitingExecution(): RoutineExecution?

    /** Todas las executions del día calendario actual. */
    fun observeExecutionsForToday(): Flow<List<RoutineExecution>>

    // ─── Comandos: lifecycle de la execution ──────────────

    /** Inserta una nueva execution en state=Running con paso 1 ya iniciado. Si no hay otra Running. */
    suspend fun startExecution(routineId: RoutineId, triggeredAt: Instant): ExecutionId

    /** Inserta una nueva execution en state=WaitingTurn (otra ya está Running). */
    suspend fun startWaitingExecution(routineId: RoutineId, requestedAt: Instant): ExecutionId

    /** Promueve una WaitingTurn a Running cuando la rutina bloqueante termina. */
    suspend fun promoteWaitingToRunning(executionId: ExecutionId, triggeredAt: Instant)

    /** Marca el paso actual como Done y avanza al siguiente. Si era el último, transiciona la execution a Completed. */
    suspend fun advanceStep(executionId: ExecutionId)

    /** Marca el paso actual como Skipped (o NotApplicable si es opcional) y avanza. */
    suspend fun skipStep(executionId: ExecutionId)

    /** Programa un postpone +N min sobre el paso actual. Actualiza step.postponeOffset y reschedule. */
    suspend fun postponeStep(executionId: ExecutionId, option: PostponeOption)

    /** Marca como Abandoned (timeout 2h). */
    suspend fun abandonExecution(executionId: ExecutionId)

    /** Marca como Lost por superposición (timeout 30 min). */
    suspend fun loseExecutionByOverlap(executionId: ExecutionId)

    /** Borra todas las executions de días anteriores al actual. */
    suspend fun purgeOldExecutions()
}

/** Snapshot consolidado de la rutina activa para la UI. */
data class ActiveExecutionSnapshot(
    val executionId: ExecutionId,
    val routine: Routine,
    val currentStep: Step,
    val currentStepOrder: Int,
    val totalSteps: Int,
    val stepStartedAt: Instant,
    val isLastStep: Boolean,
    val pastSteps: List<StepExecution>,  // historial dentro de la rutina actual
)
```

## Side effects por método

| Método | Persiste en | Side effects externos |
|---|---|---|
| `startExecution` | `routine_executions` (insert, state=Running) + `step_executions` (insert paso 1, state=Pending → Running) | (none — el `AlarmRingService` ya está iniciado por el Receiver que llamó al UseCase) |
| `startWaitingExecution` | `routine_executions` (insert, state=WaitingTurn) | (none — el `NotifyWaitingUseCase` separado emite la notif "esperando") |
| `promoteWaitingToRunning` | `routine_executions` (update state=Running, set triggeredAt) + `step_executions` (insert paso 1) | (caller — usualmente `CompleteRoutineUseCase` que orquesta handover — arranca el `AlarmRingService` para la nueva execution) |
| `advanceStep` | `step_executions` (update Done + finished_at) + `step_executions` (insert paso N+1, started_at) | Si era el último: actualiza también `routine_executions.state=Completed` y `completed_at` |
| `skipStep` | `step_executions` (update Skipped o NotApplicable + finished_at) + `step_executions` (insert paso N+1) | Si era el último opcional/obligatorio saltado: transiciona como `advanceStep`. |
| `postponeStep` | `step_executions` (update postpone_offset_minutes += delta, reset started_at = now + delta) | El UseCase `PostponeStepUseCase` que llama también programa una notif normal con AlarmManager para `now + delta`; el repo no la programa. |
| `abandonExecution` | `routine_executions` (state=Abandoned, abandoned_at) | (caller — `AbandonRoutineUseCase` — para el service) |
| `loseExecutionByOverlap` | `routine_executions` (state=Lost, lost_at) | (caller — `LoseRoutineByOverlapUseCase` — emite notif silenciosa, reprograma para mañana) |
| `purgeOldExecutions` | DELETE rows where `scheduled_for_day < today` | (none) |

## Invariantes (enforced en el repo)

1. **A lo sumo una `Running`** en toda la tabla a cualquier momento. Si se intenta `startExecution` cuando ya hay otra `Running`, el repo lanza `IllegalStateException`.
2. **A lo sumo una `WaitingTurn`** en toda la tabla. Si se intenta `startWaitingExecution` con otra ya WaitingTurn, el repo lanza `IllegalStateException` (la 3ra rutina superpuesta se descarta — ver R5).
3. **`currentStepOrder` es no-null IFF state=Running** (todos los demás states son no-actionable).
4. **Estados terminales son terminales**: una execution en Completed/Abandoned/Lost no puede transicionar a otro state. Cualquier intento lanza `IllegalStateException`.
5. **`(routineId, scheduledForDay) UNIQUE`**: máximo una execution por rutina por día. Aplicado por Room UNIQUE INDEX y validado en `startExecution`.

## Contract guarantees

| Garantía | Cómo se cumple |
|---|---|
| `observeActiveExecution()` emite ≤1 elemento | Invariant 1 |
| Tras `startExecution`, el flow emite immediately | Room InvalidationTracker |
| Tras `advanceStep`, el snapshot refleja el paso siguiente | Insert + update son una sola transacción Room |
| Tras `abandonExecution`, el flow emite null | El query es `WHERE state='RUNNING'` |

## Testabilidad

- **Unit tests JVM** del state machine: `FakeExecutionRepository` que implementa la interfaz con un `MutableStateFlow` y un mapa in-memory. Tests para cada UseCase verifican que las invariantes se respetan.
- **Integration tests instrumentados** de `ExecutionRepositoryImpl`: con Room in-memory + seed mínimo. Verifica que UNIQUE constraint funciona, transacciones son atómicas, queries son correctas.

## Errores

| Error | Cuándo | Comportamiento |
|---|---|---|
| `IllegalStateException("multiple Running")` | Tras un bug que rompió la invariant 1 | Propaga al caller (UseCase). Lo que decide qué hacer es el caller — típicamente loguear + reset (`abandonExecution` de la duplicada). |
| `IllegalStateException("invalid transition: X → Y")` | Llamada de método incompatible con el state actual | Lo mismo. |
| `SQLiteException` | Corruption, disk full, etc. | Burbujea — la app crashea. No retry. |
| ID no existente | `advanceStep(invalidId)` | `IllegalArgumentException`. |

Los errores son síntomas de bugs, no de estado normal. El repo no intenta recovery automático.
