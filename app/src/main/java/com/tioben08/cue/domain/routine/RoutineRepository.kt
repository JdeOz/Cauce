package com.tioben08.cue.domain.routine

import kotlinx.coroutines.flow.Flow

/**
 * Repositorio del catálogo de rutinas + estado on/off persistente.
 *
 * **Side effects que SÍ están en el repo**: persistir el toggle on/off.
 *
 * **Side effects que NO están en el repo** (responsabilidad del UseCase
 * `ToggleRoutineEnabledUseCase` que llama):
 *  - Reprogramar alarmas tras un toggle.
 *  - Cancelar pre-avisos pendientes.
 *  - Marcar como `Lost` una execution si el toggle desactiva una rutina
 *    que estaba esperando turno.
 *
 * Ver `contracts/routine-repository.md` para detalle completo.
 */
interface RoutineRepository {
    /** Catálogo completo + estado on/off actual, ordenado por `order_in_day`. */
    fun observeAllRoutines(): Flow<List<RoutineWithEnabled>>

    /** Una rutina específica con todos sus pasos. */
    suspend fun getRoutine(id: RoutineId): Routine?

    /** Estado on/off observable. */
    fun observeIsEnabled(id: RoutineId): Flow<Boolean>

    /** Lectura puntual (suspend) — útil para receivers que no pueden collect. */
    suspend fun isEnabled(id: RoutineId): Boolean

    /** Persiste el toggle. NO reprograma alarmas — eso es responsabilidad del UseCase. */
    suspend fun setEnabled(id: RoutineId, enabled: Boolean)
}
