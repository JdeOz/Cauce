# Data Model — Feature 002: Rutinas guiadas

**Feature**: 002-rutinas-guiadas | **Date**: 2026-06-09

## Overview

Tres familias de datos:

1. **Catálogo** (qué son las 5 rutinas y sus pasos): inmutable post-seed. Tablas `routines` y `steps`.
2. **Configuración de usuario** (qué rutinas están ON/OFF, si completó el onboarding): mutable, lifespan = app instalada. Tablas `routine_enabled_state`, `onboarding_state`.
3. **Estado de ejecución del día** (qué está corriendo ahora, qué pasos se completaron/saltaron, qué se perdió): mutable, lifespan = el día. Se reinicia al cruzar la medianoche. Tablas `routine_executions`, `step_executions`.

Todos los IDs de dominio son **value classes** (`RoutineId(value: Long)`, `StepId(value: Long)`, `ExecutionId(value: Long)`) para evitar mezclar IDs entre entidades. En Room se almacenan como `Long`.

## Database schema (Room)

### `routines` (catálogo — 5 rows fijos)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PRIMARY KEY | 1=Matutina, 2=Mediodía, 3=Caminata, 4=Cena, 5=Nocturna |
| `name` | TEXT NOT NULL | "Matutina", "Mediodía", "Caminata", "Cena", "Nocturna" |
| `trigger_hour` | INTEGER NOT NULL | 0-23 |
| `trigger_minute` | INTEGER NOT NULL | 0-59 |
| `has_prewarning` | INTEGER NOT NULL | 0 para Matutina, 1 para el resto |
| `prewarning_offset_minutes` | INTEGER NOT NULL | 10 (default, ignorado si `has_prewarning=0`) |
| `order_in_day` | INTEGER NOT NULL | 1..5, mismo orden que `id` |

Seedeada en `RoomDatabase.Callback.onCreate()` con `RoutineSeeder.seedAll(db)`.

### `steps` (catálogo — 41 rows fijos)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PRIMARY KEY | Auto-increment dentro del seed |
| `routine_id` | INTEGER NOT NULL | FK → `routines.id`, ON DELETE CASCADE |
| `order_in_routine` | INTEGER NOT NULL | 1-based, único por `routine_id` |
| `title` | TEXT NOT NULL | "Levantarme", "Lavar cara", etc. |
| `duration_minutes` | INTEGER NOT NULL | 0 para el paso final "Dormir" sin duración |
| `is_optional` | INTEGER NOT NULL | 0 / 1 (único TRUE actual: paso "Audiolibro" en Nocturna) |
| `has_demonstration_image` | INTEGER NOT NULL | 0 / 1 (TRUE para pasos de estiramientos) |
| `demonstration_image_key` | TEXT NULL | Identificador del placeholder SVG (ej. "stretches_pectoral_doorway"). NULL si `has_demonstration_image=0` |

Index: `(routine_id, order_in_routine)` UNIQUE.

### `routine_enabled_state` (configuración — 5 rows fijos)

| Columna | Tipo | Notas |
|---|---|---|
| `routine_id` | INTEGER PRIMARY KEY | FK → `routines.id` |
| `is_enabled` | INTEGER NOT NULL | 0=OFF, 1=ON. Default seedeado: solo `routine_id=1` (Matutina) = 1; el resto = 0 |
| `last_changed_at` | INTEGER NOT NULL | Epoch millis del último toggle. Útil para debug, no para lógica. |

### `onboarding_state` (configuración — 1 row)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PRIMARY KEY | Constante 1 (single row) |
| `is_completed` | INTEGER NOT NULL | 0=no completado, 1=completado |
| `completed_at` | INTEGER NULL | Epoch millis cuando se completó. NULL si `is_completed=0` |

### `routine_executions` (estado de ejecución del día — 0..5 rows)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PRIMARY KEY AUTOINCREMENT | |
| `routine_id` | INTEGER NOT NULL | FK → `routines.id` |
| `scheduled_for_day` | TEXT NOT NULL | ISO date "YYYY-MM-DD" del día calendario al que pertenece esta execution |
| `triggered_at` | INTEGER NULL | Epoch millis del disparo real. NULL si state=Pending |
| `state` | TEXT NOT NULL | "PENDING" / "RUNNING" / "WAITING_TURN" / "COMPLETED" / "ABANDONED" / "LOST" |
| `current_step_order` | INTEGER NULL | order_in_routine del paso actual (1-based). NULL si state ∈ {PENDING, WAITING_TURN, COMPLETED, ABANDONED, LOST} |
| `waiting_since` | INTEGER NULL | Epoch millis del momento en que entró en WAITING_TURN. NULL en otros states |
| `completed_at` | INTEGER NULL | Epoch millis del cambio a COMPLETED. NULL en otros states |
| `abandoned_at` | INTEGER NULL | Epoch millis del cambio a ABANDONED. NULL en otros states |
| `lost_at` | INTEGER NULL | Epoch millis del cambio a LOST. NULL en otros states |

Index UNIQUE: `(routine_id, scheduled_for_day)` — máximo una execution por rutina por día.

### `step_executions` (estado de pasos — 0..N rows por execution)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PRIMARY KEY AUTOINCREMENT | |
| `execution_id` | INTEGER NOT NULL | FK → `routine_executions.id`, ON DELETE CASCADE |
| `step_id` | INTEGER NOT NULL | FK → `steps.id` |
| `state` | TEXT NOT NULL | "PENDING" / "DONE" / "SKIPPED" / "NOT_APPLICABLE" |
| `started_at` | INTEGER NULL | Epoch millis del momento en que se volvió "el paso actual". NULL si state=PENDING |
| `finished_at` | INTEGER NULL | Epoch millis del momento en que dejó de ser "el paso actual". NULL si state=PENDING |
| `postpone_offset_minutes` | INTEGER NULL | Suma acumulada de minutos pospuestos (0, 5, 10, 15...). NULL → 0 efectivo |

Index: `(execution_id, step_id)` UNIQUE.

## Domain models (Kotlin puro, sin Android imports)

```kotlin
// domain/routine/RoutineId.kt
@JvmInline value class RoutineId(val value: Long)
@JvmInline value class StepId(val value: Long)
@JvmInline value class ExecutionId(val value: Long)

// domain/routine/Routine.kt
data class Routine(
    val id: RoutineId,
    val name: String,
    val triggerTime: TimeOfDay,           // domain primitive (hour, minute)
    val hasPrewarning: Boolean,
    val prewarningOffset: Duration,        // 10 min, ignorado si !hasPrewarning
    val orderInDay: Int,
    val steps: List<Step>,                 // ordenado por order
)

// domain/routine/Step.kt
data class Step(
    val id: StepId,
    val orderInRoutine: Int,
    val title: String,
    val duration: Duration,
    val isOptional: Boolean,
    val demonstrationImage: DemonstrationImage?, // null si no aplica
)

sealed interface DemonstrationImage {
    data object PectoralDoorway : DemonstrationImage
    data object ChinTucks : DemonstrationImage
    data object NeckLateral : DemonstrationImage
    data object WallAngels : DemonstrationImage
    data object ScapulaElevator : DemonstrationImage
    data object CalvesWall : DemonstrationImage
    data object Hamstrings : DemonstrationImage
    data object QuadricepsStanding : DemonstrationImage
}

// domain/execution/RoutineExecution.kt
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
)

sealed interface ExecutionState {
    data object Pending : ExecutionState
    data object Running : ExecutionState
    data object WaitingTurn : ExecutionState
    data object Completed : ExecutionState
    data object Abandoned : ExecutionState
    data object Lost : ExecutionState
}

// domain/execution/StepExecution.kt
data class StepExecution(
    val executionId: ExecutionId,
    val stepId: StepId,
    val state: StepState,
    val startedAt: Instant?,
    val finishedAt: Instant?,
    val postponeOffset: Duration,
)

sealed interface StepState {
    data object Pending : StepState
    data object Done : StepState
    data object Skipped : StepState
    data object NotApplicable : StepState
}

// domain/execution/PostponeOption.kt
sealed interface PostponeOption {
    val delta: Duration
    data object FiveMin : PostponeOption { override val delta = 5.minutes }
    data object TenMin : PostponeOption { override val delta = 10.minutes }
}
```

## State machine — `RoutineExecution.state`

```
                    +---------+
                    | Pending |
                    +----+----+
                         |
            (alarma dispara, no hay otra running)
                         |
            +------------v------------+
            |         Running         |<--------+
            +-----------+-+-----------+         |
                        | |                     |
                        | | (alarma dispara,    | (usuario completa o cierra A
                        | |  otra running)      |  que estaba bloqueando a B)
                        | |                     |
                        v |                     |
              +---------+v+---------+           |
              |     WaitingTurn     +-----------+
              +-----+-----+---------+
                    |     |
                    |     | (>30 min sin que A se cierre)
                    |     |
        (usuario     |     v
        completa el  |  +--+--+
         último     |  | Lost |
          paso)     |  +-----+
                    v
              +-----+-----+      (>2h sin completar)
              | Completed |  +---->  +-----------+
              +-----------+          | Abandoned |
                                     +-----------+
```

### Transiciones válidas

| From | Trigger | To | Side effect |
|---|---|---|---|
| Pending | Alarma dispara, no hay otra Running | Running | Crear StepExecution para paso 1, set `triggered_at`, `current_step_order=1`, lanzar `AlarmRingService` |
| Pending | Alarma dispara, hay otra Running | WaitingTurn | Set `waiting_since`, mostrar notif "esperando", programar OverlapTimeoutWorker(+30min) |
| WaitingTurn | Rutina bloqueante (otra) pasa a Completed/Abandoned/Lost | Running | Set `triggered_at` (= ahora), crear StepExecution paso 1, lanzar service |
| WaitingTurn | OverlapTimeoutWorker dispara | Lost | Set `lost_at`, cancelar notif "esperando", emitir notif silenciosa "no entró hoy", reprogramar para mañana |
| Running | Usuario completa último paso | Completed | Set `completed_at`, mostrar pantalla "Rutina completada" 10s, dispatch handover si hay WaitingTurn |
| Running | 2h desde `triggered_at` sin completar | Abandoned | Set `abandoned_at`, parar service, dispatch handover si hay WaitingTurn |
| Running | (no transición desde Running por superposición — la nueva rutina pasa a WaitingTurn) | — | — |

Transiciones inválidas (deben lanzar `IllegalStateException` en el repository):
- Cualquier transición desde Completed / Abandoned / Lost (estados terminales).
- Pending → Pending, Running → Running, etc. (no-op).
- Pending → Completed/Abandoned/Lost (sin pasar por Running/WaitingTurn).

## State machine — `StepExecution.state`

```
              +---------+
              | Pending |
              +----+----+
                   |
        +----------+----------+--------+--------+
        |          |          |        |        |
   (Ya lo hice) (Saltar)  (Saltar     ...      ...
                          opcional)
        |          |          |
        v          v          v
   +----+----+ +---+----+ +---+------------+
   |  Done   | |Skipped | | NotApplicable  |
   +---------+ +--------+ +----------------+
```

Reglas:
- `NotApplicable` solo es válido si el `step.isOptional == true`.
- `Skipped` se aplica a pasos no opcionales que el usuario salta manualmente. (Si un paso opcional se salta, se mapea a `NotApplicable`, no a `Skipped`.)
- Done/Skipped/NotApplicable son terminales.

## DAOs

```kotlin
// data/routine/db/RoutineDao.kt
@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY order_in_day")
    fun observeAllRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutine(id: Long): RoutineEntity?

    @Query("SELECT * FROM steps WHERE routine_id = :routineId ORDER BY order_in_routine")
    suspend fun getStepsForRoutine(routineId: Long): List<StepEntity>

    @Query("SELECT * FROM routine_enabled_state ORDER BY routine_id")
    fun observeEnabledState(): Flow<List<RoutineEnabledStateEntity>>

    @Query("SELECT is_enabled FROM routine_enabled_state WHERE routine_id = :id")
    fun observeIsEnabled(id: Long): Flow<Int>

    @Update
    suspend fun updateEnabledState(state: RoutineEnabledStateEntity)
}

// data/execution/db/ExecutionDao.kt
@Dao
interface ExecutionDao {
    @Query("SELECT * FROM routine_executions WHERE state = 'RUNNING' LIMIT 1")
    fun observeActiveExecution(): Flow<RoutineExecutionEntity?>

    @Query("SELECT * FROM routine_executions WHERE state = 'WAITING_TURN' LIMIT 1")
    suspend fun getWaitingExecution(): RoutineExecutionEntity?

    @Query("SELECT * FROM routine_executions WHERE scheduled_for_day = :day")
    fun observeExecutionsForDay(day: String): Flow<List<RoutineExecutionEntity>>

    @Insert
    suspend fun insertExecution(execution: RoutineExecutionEntity): Long

    @Update
    suspend fun updateExecution(execution: RoutineExecutionEntity)

    @Query("SELECT * FROM step_executions WHERE execution_id = :executionId ORDER BY id")
    fun observeStepExecutions(executionId: Long): Flow<List<StepExecutionEntity>>

    @Insert
    suspend fun insertStepExecution(stepExecution: StepExecutionEntity): Long

    @Update
    suspend fun updateStepExecution(stepExecution: StepExecutionEntity)
}

// data/onboarding/db/OnboardingStateDao.kt
@Dao
interface OnboardingStateDao {
    @Query("SELECT * FROM onboarding_state WHERE id = 1")
    fun observeState(): Flow<OnboardingStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: OnboardingStateEntity)
}
```

## Validaciones (en repository, no en entity)

- **`RoutineRepository.setEnabled(id, enabled)`** — actualiza `routine_enabled_state.is_enabled` y dispara `ReprogramAllAlarmsUseCase` como side effect (no como cascada de Room, sino orquestado en el use case que llama).
- **`ExecutionRepository.startExecution(routineId, triggeredAt)`** — valida que no haya otra execution para la misma `(routineId, scheduledForDay)`. Si la hay, error (no debería pasar; el Receiver verifica antes).
- **`ExecutionRepository.advanceStep(executionId)`** — valida que `state == Running` y que `currentStepOrder` no sea el último. Si era el último, transiciona a `Completed`.
- **`ExecutionRepository.skipStep(executionId)`** — valida que `state == Running`. Si el step actual es opcional, marca StepExecution como `NotApplicable`; si no, como `Skipped`. Avanza al siguiente.
- **`ExecutionRepository.postponeStep(executionId, option)`** — valida `state == Running`. Suma `option.delta` al `step_executions.postpone_offset_minutes` del paso actual, programa una notif normal para `now + delta`, y cambia el `started_at` efectivo del paso (para que el timer wall-time se ajuste).
- **`ExecutionRepository.completeExecution(executionId)`** — valida que `state == Running` y que todos los steps estén en estado terminal. Set `state = Completed`, `completed_at = now`. Dispatch handover.
- **`ExecutionRepository.abandonExecution(executionId)`** — valida `state == Running`. Set `state = Abandoned`, `abandoned_at = now`. Dispatch handover.
- **`ExecutionRepository.loseExecutionByOverlap(executionId)`** — valida `state == WaitingTurn`. Set `state = Lost`, `lost_at = now`. Reprogramar la rutina para mañana.

## Data volume y retención

- **5 rutinas + 41 pasos fijos** → ~46 rows totales en catálogo, jamás cambian post-seed.
- **5 rows configuración** → invariantes.
- **0..5 routine_executions** por día. La feature NO mantiene historial: al cruzar la medianoche, las executions del día anterior se **borran** (un job nocturno simple `BroadcastReceiver` en `ACTION_DATE_CHANGED`, o lazy check al primer `getCurrentRoutineUseCase()` del nuevo día). Esto está alineado con "sin streaks, sin stats" — el día anterior no importa para la UI; lo que importa es hoy y mañana.

> **Nota para features futuras**: si llegamos a querer stats / historial, se preserva la tabla `routine_executions` (no se borra) y se añade un campo `archived_at`. Esa feature no es 002.

## Migrations

- **v1 (initial)**: crea las 6 tablas y seedea `routines`, `steps`, `routine_enabled_state`. `onboarding_state` se inicia vacía y se crea al primer arranque del app desde un `OnboardingRepositoryImpl.ensureInitialized()`.
- **No migrations v→v** son esperadas durante la implementación de feature 002. Cualquier cambio de schema durante development implica `fallbackToDestructiveMigration()` solo en debug builds.

## Seed data (referenciado por R1 y por el Seeder)

Las 5 rutinas y sus pasos son exactamente lo que está en `spec.md` sección "Las 5 rutinas (hardcoded)". La Caminata tiene **11 pasos** efectivos (el "Volver a casa" fusionado, según Assumption del spec). El paso "Dormir" de la Nocturna tiene `duration_minutes = 0` (sin duración estimada).
