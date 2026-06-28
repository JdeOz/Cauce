package com.tioben08.cue.data.routine.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * FROM routines ORDER BY order_in_day")
    fun observeAllRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutine(id: Long): RoutineEntity?

    @Query("SELECT * FROM steps WHERE routine_id = :routineId ORDER BY order_in_routine")
    suspend fun getStepsForRoutine(routineId: Long): List<StepEntity>

    @Query("SELECT * FROM steps ORDER BY routine_id, order_in_routine")
    suspend fun getAllSteps(): List<StepEntity>

    @Query("SELECT * FROM routine_enabled_state ORDER BY routine_id")
    fun observeEnabledState(): Flow<List<RoutineEnabledStateEntity>>

    @Query("SELECT is_enabled FROM routine_enabled_state WHERE routine_id = :id")
    fun observeIsEnabled(id: Long): Flow<Boolean?>

    @Query("SELECT is_enabled FROM routine_enabled_state WHERE routine_id = :id")
    suspend fun isEnabled(id: Long): Boolean?

    @Update
    suspend fun updateEnabledState(state: RoutineEnabledStateEntity)

    /**
     * Feature 003 — Configura el método de apagado por QR de la rutina.
     * Atómico: ambas columnas se escriben en la misma sentencia. La invariante
     * `(requires_qr=1 ↔ qr_payload IS NOT NULL)` la enforza el repository
     * antes de invocar este query (Room no soporta CHECK declarativos).
     */
    @Query("UPDATE routines SET requires_qr = :requiresQr, qr_payload = :qrPayload WHERE id = :routineId")
    suspend fun updateQrConfig(routineId: Long, requiresQr: Int, qrPayload: String?)
}
