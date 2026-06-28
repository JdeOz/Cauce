package com.tioben08.cue.data.routine

import android.util.Log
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

fun RoutineEntity.toDomain(steps: List<StepEntity>): Routine {
    // Feature 003 FR-019 — defensa contra DB inconsistente (no debería ocurrir
    // gracias a la invariante de `Routine.init` + transacción en repository,
    // pero migraciones mal hechas o corrupción podrían dejar requires_qr=1 con
    // qr_payload nulo/vacío). Normalizamos a ButtonTap degradado y logueamos.
    val safeRequiresQr = requiresQr && !qrPayload.isNullOrEmpty()
    if (requiresQr && qrPayload.isNullOrEmpty()) {
        // runCatching: Log.w lanza RuntimeException en tests JVM puros (no
        // hay runtime Android). En producción funciona normal.
        runCatching {
            Log.w(
                "RoutineMapper",
                "Rutina $id tiene requires_qr=1 pero qr_payload null/vacío. Degradando a ButtonTap."
            )
        }
    }
    return Routine(
        id = RoutineId(id),
        name = name,
        triggerTime = TimeOfDay(triggerHour, triggerMinute),
        hasPrewarning = hasPrewarning,
        prewarningOffset = Duration.ofMinutes(prewarningOffsetMinutes.toLong()),
        orderInDay = orderInDay,
        steps = steps.map { it.toDomain() },
        requiresQr = safeRequiresQr,
        qrPayload = if (safeRequiresQr) qrPayload else null,
    )
}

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
