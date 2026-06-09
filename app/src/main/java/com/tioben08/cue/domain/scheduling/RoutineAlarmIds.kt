package com.tioben08.cue.domain.scheduling

import com.tioben08.cue.domain.routine.RoutineId

/**
 * ID-numbering determinista para PendingIntent.requestCode de las alarmas
 * de rutinas. Función pura sin estado para que sea trivialmente testeable.
 *
 * - TRIGGER: offset 1000 → IDs en `1001..1005` (5 rutinas).
 * - PREWARNING: offset 2000 → IDs en `2002..2005` (4 rutinas, la matutina
 *   no tiene pre-aviso).
 *
 * No colisiona con IDs de feature 001 (que usaban valores bajos como 1, 2).
 *
 * Ver `research.md` R2 y `contracts/routine-trigger-broadcast.md`.
 */
object RoutineAlarmIds {
    private const val TRIGGER_OFFSET = 1000
    private const val PREWARNING_OFFSET = 2000

    fun idFor(routineId: RoutineId, kind: AlarmKind): Int = when (kind) {
        AlarmKind.TRIGGER -> TRIGGER_OFFSET + routineId.value.toInt()
        AlarmKind.PREWARNING -> PREWARNING_OFFSET + routineId.value.toInt()
    }
}
