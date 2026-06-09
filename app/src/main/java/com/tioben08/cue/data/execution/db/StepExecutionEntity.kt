package com.tioben08.cue.data.execution.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Estado de un paso dentro de una ejecución.
 *
 * `(execution_id, step_id)` único — un solo registro por (ejecución, paso).
 *
 * `started_at` es base del timer wall-time (ADR-015). `postpone_offset_minutes`
 * acumula tiempo pospuesto manualmente sobre el paso.
 */
@Entity(
    tableName = "step_executions",
    foreignKeys = [
        ForeignKey(
            entity = RoutineExecutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["execution_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["execution_id", "step_id"], unique = true),
        Index(value = ["execution_id"]),
    ],
)
data class StepExecutionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "execution_id") val executionId: Long,
    @ColumnInfo(name = "step_id") val stepId: Long,
    @ColumnInfo(name = "state") val state: String,
    @ColumnInfo(name = "started_at") val startedAt: Long?,
    @ColumnInfo(name = "finished_at") val finishedAt: Long?,
    @ColumnInfo(name = "postpone_offset_minutes") val postponeOffsetMinutes: Long?,
)
