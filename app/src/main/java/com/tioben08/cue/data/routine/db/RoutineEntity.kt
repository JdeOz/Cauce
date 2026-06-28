package com.tioben08.cue.data.routine.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una rutina del catálogo. 5 rows fijos seedeados al primer arranque (ADR-014).
 *
 * - `id` 1..5 ⟷ Matutina, Mediodía, Caminata, Cena, Nocturna (en ese orden).
 * - `has_prewarning = 0` para Matutina, `1` para el resto.
 */
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey
    val id: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "trigger_hour") val triggerHour: Int,
    @ColumnInfo(name = "trigger_minute") val triggerMinute: Int,
    @ColumnInfo(name = "has_prewarning") val hasPrewarning: Boolean,
    @ColumnInfo(name = "prewarning_offset_minutes") val prewarningOffsetMinutes: Int,
    @ColumnInfo(name = "order_in_day") val orderInDay: Int,
    @ColumnInfo(name = "requires_qr", defaultValue = "0") val requiresQr: Boolean = false,
    @ColumnInfo(name = "qr_payload") val qrPayload: String? = null,
)
