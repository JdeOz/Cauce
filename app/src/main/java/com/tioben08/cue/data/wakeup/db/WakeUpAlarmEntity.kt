package com.tioben08.cue.data.wakeup.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Feature 004 — Despertador single-row. id siempre = 1L.
 *
 * Default row insertada por MIGRATION_2_3 con isEnabled=0 y qr_payload=null,
 * stage_one_hour=7, stage_one_minute=45, gap_minutes=15.
 */
@Entity(tableName = "wake_up_alarms")
data class WakeUpAlarmEntity(
    @PrimaryKey
    val id: Long = 1L,
    @ColumnInfo(name = "stage_one_hour") val stageOneHour: Int,
    @ColumnInfo(name = "stage_one_minute") val stageOneMinute: Int,
    @ColumnInfo(name = "gap_minutes") val gapMinutes: Int = 15,
    @ColumnInfo(name = "qr_payload") val qrPayload: String?,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean,
)
