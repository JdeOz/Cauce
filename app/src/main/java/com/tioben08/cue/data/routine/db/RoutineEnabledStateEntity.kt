package com.tioben08.cue.data.routine.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Estado on/off de cada rutina, persistente entre sesiones.
 *
 * Default seedeado al primer arranque: solo `routine_id=1` (Matutina) tiene
 * `is_enabled=true`; las otras 4 están en false (FR-004).
 */
@Entity(tableName = "routine_enabled_state")
data class RoutineEnabledStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "routine_id") val routineId: Long,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean,
    @ColumnInfo(name = "last_changed_at") val lastChangedAt: Long,
)
