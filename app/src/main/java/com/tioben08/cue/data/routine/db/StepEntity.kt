package com.tioben08.cue.data.routine.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un paso de una rutina. 39 rows fijos seedeados al primer arranque.
 *
 * `(routine_id, order_in_routine)` único — no se pueden duplicar pasos
 * con el mismo orden en la misma rutina.
 *
 * `demonstration_image_key` es la `simpleName` del `data object` de
 * `DemonstrationImage` (ver `Converters.kt`).
 */
@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routine_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["routine_id", "order_in_routine"], unique = true),
    ],
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "routine_id") val routineId: Long,
    @ColumnInfo(name = "order_in_routine") val orderInRoutine: Int,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "duration_minutes") val durationMinutes: Long,
    @ColumnInfo(name = "is_optional") val isOptional: Boolean,
    @ColumnInfo(name = "demonstration_image_key") val demonstrationImageKey: String?,
)
