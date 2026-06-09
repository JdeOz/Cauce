package com.tioben08.cue.data.db

import androidx.room.TypeConverter
import com.tioben08.cue.domain.execution.ExecutionState
import com.tioben08.cue.domain.execution.StepState
import com.tioben08.cue.domain.routine.DemonstrationImage
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Type converters compartidos por todas las entities Room de Cauce.
 *
 * Estrategia: persistir todos los timestamps como `epochMilli` (Long),
 * fechas como ISO yyyy-MM-dd (String), duraciones como minutos (Long),
 * y enums como `name` (String). Los `data object`s de `DemonstrationImage`
 * usan el `simpleName` como key serializable.
 */
class Converters {

    // ── Instant ↔ Long ──
    @TypeConverter fun instantToMillis(value: Instant?): Long? = value?.toEpochMilli()
    @TypeConverter fun millisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    // ── LocalDate ↔ String ──
    @TypeConverter fun localDateToString(value: LocalDate?): String? = value?.toString()
    @TypeConverter fun stringToLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    // ── Duration ↔ Long (minutos) ──
    @TypeConverter fun durationToMinutes(value: Duration?): Long? = value?.toMinutes()
    @TypeConverter fun minutesToDuration(value: Long?): Duration? = value?.let(Duration::ofMinutes)

    // ── ExecutionState ↔ String ──
    @TypeConverter fun executionStateToString(value: ExecutionState?): String? = value?.name
    @TypeConverter fun stringToExecutionState(value: String?): ExecutionState? =
        value?.let { runCatching { ExecutionState.valueOf(it) }.getOrNull() }

    // ── StepState ↔ String ──
    @TypeConverter fun stepStateToString(value: StepState?): String? = value?.name
    @TypeConverter fun stringToStepState(value: String?): StepState? =
        value?.let { runCatching { StepState.valueOf(it) }.getOrNull() }

    // ── DemonstrationImage ↔ String ──
    @TypeConverter
    fun demonstrationImageToString(value: DemonstrationImage?): String? = when (value) {
        DemonstrationImage.PectoralDoorway -> "PectoralDoorway"
        DemonstrationImage.ChinTucks -> "ChinTucks"
        DemonstrationImage.NeckLateral -> "NeckLateral"
        DemonstrationImage.WallAngels -> "WallAngels"
        DemonstrationImage.ScapulaElevator -> "ScapulaElevator"
        DemonstrationImage.CalvesWall -> "CalvesWall"
        DemonstrationImage.Hamstrings -> "Hamstrings"
        DemonstrationImage.QuadricepsStanding -> "QuadricepsStanding"
        null -> null
    }

    @TypeConverter
    fun stringToDemonstrationImage(value: String?): DemonstrationImage? = when (value) {
        "PectoralDoorway" -> DemonstrationImage.PectoralDoorway
        "ChinTucks" -> DemonstrationImage.ChinTucks
        "NeckLateral" -> DemonstrationImage.NeckLateral
        "WallAngels" -> DemonstrationImage.WallAngels
        "ScapulaElevator" -> DemonstrationImage.ScapulaElevator
        "CalvesWall" -> DemonstrationImage.CalvesWall
        "Hamstrings" -> DemonstrationImage.Hamstrings
        "QuadricepsStanding" -> DemonstrationImage.QuadricepsStanding
        else -> null
    }
}
