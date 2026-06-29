package com.tioben08.cue.data.execution.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExecutionDao {

    // ── Routine executions ────────────────────────────────────────────

    @Query("SELECT * FROM routine_executions WHERE state = 'Running' LIMIT 1")
    fun observeActiveExecution(): Flow<RoutineExecutionEntity?>

    @Query("SELECT * FROM routine_executions WHERE state = 'Running' LIMIT 1")
    suspend fun getActiveExecution(): RoutineExecutionEntity?

    @Query("SELECT * FROM routine_executions WHERE state = 'WaitingTurn' LIMIT 1")
    suspend fun getWaitingExecution(): RoutineExecutionEntity?

    @Query("SELECT * FROM routine_executions WHERE scheduled_for_day = :day ORDER BY id")
    fun observeExecutionsForDay(day: String): Flow<List<RoutineExecutionEntity>>

    @Query("SELECT * FROM routine_executions WHERE id = :id")
    suspend fun getById(id: Long): RoutineExecutionEntity?

    @Query("SELECT * FROM routine_executions WHERE routine_id = :routineId AND scheduled_for_day = :day LIMIT 1")
    suspend fun findByRoutineAndDay(routineId: Long, day: String): RoutineExecutionEntity?

    @Insert
    suspend fun insertExecution(execution: RoutineExecutionEntity): Long

    @Update
    suspend fun updateExecution(execution: RoutineExecutionEntity)

    @Query("DELETE FROM routine_executions WHERE scheduled_for_day < :today")
    suspend fun deleteExecutionsOlderThan(today: String): Int

    /** Solo para testing (debug builds via EXTRA_FORCE). Borra la ejecución
     *  de una rutina específica para el día dado, si existe. */
    @Query("DELETE FROM routine_executions WHERE routine_id = :routineId AND scheduled_for_day = :day")
    suspend fun deleteByRoutineAndDay(routineId: Long, day: String): Int

    /**
     * Feature 003 FR-018 — marca la ejecución como apagada por el botón de
     * emergencia "No puedo escanear" tras 60s sin escaneo exitoso. NO cambia
     * el estado de la ejecución (eso lo hace el flujo normal de advance/skip
     * inmediatamente después).
     */
    @Query("UPDATE routine_executions SET emergency_dismiss = 1 WHERE id = :executionId")
    suspend fun markEmergencyDismiss(executionId: Long)

    // ── Step executions ───────────────────────────────────────────────

    @Query("SELECT * FROM step_executions WHERE execution_id = :executionId ORDER BY id")
    fun observeStepExecutions(executionId: Long): Flow<List<StepExecutionEntity>>

    @Query("SELECT * FROM step_executions WHERE execution_id = :executionId ORDER BY id")
    suspend fun getStepExecutions(executionId: Long): List<StepExecutionEntity>

    @Query("SELECT * FROM step_executions WHERE execution_id = :executionId AND step_id = :stepId LIMIT 1")
    suspend fun getStepExecution(executionId: Long, stepId: Long): StepExecutionEntity?

    @Insert
    suspend fun insertStepExecution(stepExecution: StepExecutionEntity): Long

    @Update
    suspend fun updateStepExecution(stepExecution: StepExecutionEntity)
}
