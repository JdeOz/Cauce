package com.tioben08.cue.data.routine

import com.tioben08.cue.data.routine.db.RoutineEntity
import com.tioben08.cue.data.routine.db.StepEntity
import com.tioben08.cue.domain.routine.DemonstrationImage
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.Step
import com.tioben08.cue.domain.routine.StepId
import com.tioben08.cue.domain.routine.TimeOfDay
import java.time.Duration

/**
 * Conversiones entity ↔ domain para el catálogo de rutinas y pasos.
 *
 * Mappers son funciones puras sin Android imports (se podrían mover a `domain/`
 * en una refactor futura si se quiere; aquí conservamos la convención
 * "mapper en data" porque conoce las entities).
 */

fun RoutineEntity.toDomain(steps: List<StepEntity>): Routine = Routine(
    id = RoutineId(id),
    name = name,
    triggerTime = TimeOfDay(triggerHour, triggerMinute),
    hasPrewarning = hasPrewarning,
    prewarningOffset = Duration.ofMinutes(prewarningOffsetMinutes.toLong()),
    orderInDay = orderInDay,
    steps = steps.map { it.toDomain() },
)

fun StepEntity.toDomain(): Step = Step(
    id = StepId(id),
    orderInRoutine = orderInRoutine,
    title = title,
    duration = Duration.ofMinutes(durationMinutes),
    isOptional = isOptional,
    demonstrationImage = demonstrationImageKey?.let(::keyToDemonstrationImage),
)

private fun keyToDemonstrationImage(key: String): DemonstrationImage? = when (key) {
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
