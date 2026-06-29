package com.tioben08.cue.data.wakeup

import com.tioben08.cue.data.wakeup.db.WakeUpAlarmEntity
import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import com.tioben08.cue.domain.wakeup.WakeUpAlarmId

fun WakeUpAlarmEntity.toDomain(): WakeUpAlarm {
    // Defensa contra DB inconsistente: si isEnabled=true sin payload (no
    // debería ocurrir por invariante de Routine equivalente), normalizamos
    // a disabled. Análogo al patrón usado en RoutineMapper (feature 003).
    val safeEnabled = isEnabled && !qrPayload.isNullOrEmpty()
    return WakeUpAlarm(
        id = WakeUpAlarmId(id),
        stageOneTime = TimeOfDay(stageOneHour, stageOneMinute),
        gapMinutes = gapMinutes,
        qrPayload = if (safeEnabled) qrPayload else null,
        isEnabled = safeEnabled,
    )
}

fun WakeUpAlarm.toEntity(): WakeUpAlarmEntity = WakeUpAlarmEntity(
    id = id.value,
    stageOneHour = stageOneTime.hour,
    stageOneMinute = stageOneTime.minute,
    gapMinutes = gapMinutes,
    qrPayload = qrPayload,
    isEnabled = isEnabled,
)
