# Contract — RoutineRepository

**Layer**: domain/routine (interfaz) + data/routine (impl)

**Sin dependencias Android en la interfaz** (Constitution principle II).

## Interface

```kotlin
package com.tioben08.cue.domain.routine

interface RoutineRepository {
    /** Catálogo completo de rutinas con su estado on/off actual, ordenado por order_in_day. */
    fun observeAllRoutines(): Flow<List<RoutineWithEnabled>>

    /** Una rutina específica con todos sus pasos. */
    suspend fun getRoutine(id: RoutineId): Routine?

    /** Flujo del estado de activación de una rutina específica. */
    fun observeIsEnabled(id: RoutineId): Flow<Boolean>

    /** Lee directo (suspend) el estado actual. Útil para lógica de receivers que no pueden suspender en collectors. */
    suspend fun isEnabled(id: RoutineId): Boolean

    /** Cambia el estado on/off de una rutina. Persiste en Room. **NO reprograma alarmas**: eso es responsabilidad del UseCase `ToggleRoutineEnabledUseCase`. */
    suspend fun setEnabled(id: RoutineId, enabled: Boolean)
}

/** Helper data class para componer routine + enabled en una sola lectura del Flow. */
data class RoutineWithEnabled(
    val routine: Routine,
    val isEnabled: Boolean,
)
```

## Métodos detallados

### `observeAllRoutines(): Flow<List<RoutineWithEnabled>>`

- **Source**: Join entre `routines`, `steps`, `routine_enabled_state`.
- **Emite**: lista con las 5 rutinas en orden de `order_in_day`. Cada `Routine` incluye sus pasos (lista no vacía).
- **Cuándo emite**: al subscribirse + cada vez que cambia `routine_enabled_state.is_enabled` (Room reactivity).
- **Cuándo NO emite**: cambios en otras tablas (executions). Esas vienen de `ExecutionRepository`.

Implementación Room (`RoutineRepositoryImpl`):

```kotlin
override fun observeAllRoutines(): Flow<List<RoutineWithEnabled>> {
    return combine(
        routineDao.observeAllRoutines(),
        routineDao.observeEnabledState(),
    ) { routineEntities, enabledEntities ->
        val enabledById = enabledEntities.associate { it.routineId to (it.isEnabled == 1) }
        routineEntities.map { entity ->
            val steps = routineDao.getStepsForRoutine(entity.id)
            RoutineWithEnabled(
                routine = entity.toDomain(steps),
                isEnabled = enabledById[entity.id] ?: false,
            )
        }
    }
}
```

### `getRoutine(id): Routine?`

- **Source**: single-row query + load de sus steps.
- **Returns**: `Routine` con su `steps: List<Step>` poblada en orden.
- Si no existe el ID (no debería pasar — son 5 fijas): retorna `null`. UseCases hacen `?: error("Routine ${id.value} no existe")` defensive.

### `observeIsEnabled(id): Flow<Boolean>`

- **Source**: `RoutineDao.observeIsEnabled(id)` que retorna `Flow<Int>` (0/1), mapeado a Bool en el repo.

### `isEnabled(id): Boolean`

- **Source**: query directo (suspend), sin observación. Para usar en `BroadcastReceiver.onReceive` donde no se puede collect.

### `setEnabled(id, enabled): Unit`

- **Side effect**: persiste en `routine_enabled_state` con `last_changed_at = now`.
- **Side effect (no aquí)**: NO reprograma alarmas. El UseCase `ToggleRoutineEnabledUseCase` llama a `setEnabled` y luego a `ReprogramAllAlarmsUseCase.execute()` (separation of concerns).

## Contract guarantees

| Garantía | Cómo se cumple |
|---|---|
| Las 5 rutinas existen siempre después del primer arranque | Seed en `RoomDatabase.Callback.onCreate()` |
| `observeAllRoutines()` siempre emite las 5 (orden estable) | Ordenado por `order_in_day` que es 1..5 |
| Cambios en `setEnabled` se propagan a `observeIsEnabled` en <100ms (Flow Room) | Room SQLite triggers + InvalidationTracker |
| Mutaciones son thread-safe | Room maneja el threading; el repo no añade locks |
| No hay corrupción de catálogo (steps sin routine, routines sin steps) | FK + ON DELETE CASCADE; seed seedea atomic |

## Side effects que SÍ están en el repo

- Persistir el toggle (`setEnabled`).

## Side effects que NO están en el repo (responsabilidad de UseCases o coordinadores externos)

- Reprogramar alarmas tras un toggle.
- Cancelar pre-avisos pendientes en notif tray.
- Marcar como Lost una execution si el toggle desactiva una rutina mientras estaba WaitingTurn.

Esta separación honra el principio de Single Responsibility: el repository solo persiste; los UseCases orquestan.

## Testabilidad

- **Unit tests JVM**: `FakeRoutineRepository` implementa la interfaz con un `MutableStateFlow<List<RoutineWithEnabled>>` para emisiones programables. Sin Android.
- **Integration tests instrumentados**: `RoutineRepositoryImpl` se prueba con una `RoomDatabase.Builder.inMemoryDatabaseBuilder()` + el `RoutineSeeder` real. Verifica que el seed deja 5 rutinas con 39 pasos efectivos.

## Errores

El repo nunca lanza excepciones de dominio (los métodos retornan tipos nullable o se asume estado válido). Errores de Room (db corruption, etc.) burbujean como excepciones Kotlin — la app debería crashear (es estado inrecuperable). No se intenta retry ni recovery automático para errors de DB.
