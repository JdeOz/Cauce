package com.tioben08.cue.data.execution.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Estado de ejecución de una rutina dentro de un día calendario.
 *
 * - `(routine_id, scheduled_for_day)` único: máximo una ejecución por rutina por día.
 * - `state` se persiste como String (ver `Converters.kt`).
 * - Los campos `current_step_order`, `waiting_since`, `completed_at`,
 *   `abandoned_at`, `lost_at` solo son no-null en los estados respectivos.
 */
@Entity(
    tableName = "routine_executions",
    indices = [
        Index(value = ["routine_id", "scheduled_for_day"], unique = true),
    ],
)
data class RoutineExecutionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "routine_id") val routineId: Long,
    @ColumnInfo(name = "scheduled_for_day") val scheduledForDay: String, // ISO yyyy-MM-dd
    @ColumnInfo(name = "triggered_at") val triggeredAt: Long?,
    @ColumnInfo(name = "state") val state: String,
    @ColumnInfo(name = "current_step_order") val currentStepOrder: Int?,
    @ColumnInfo(name = "waiting_since") val waitingSince: Long?,
    @ColumnInfo(name = "completed_at") val completedAt: Long?,
    @ColumnInfo(name = "abandoned_at") val abandonedAt: Long?,
    @ColumnInfo(name = "lost_at") val lostAt: Long?,
    @ColumnInfo(name = "emergency_dismiss", defaultValue = "0") val emergencyDismiss: Boolean = false,
)
