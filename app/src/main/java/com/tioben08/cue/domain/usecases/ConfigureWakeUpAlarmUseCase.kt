package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import javax.inject.Inject

/**
 * Feature 004 — Aplica una nueva configuración al despertador y reprograma
 * las dos etapas con `WakeUpScheduler`. Atómico: persiste primero, programa
 * después. Si `enabled=false`, persiste disabled y cancela alarmas.
 */
class ConfigureWakeUpAlarmUseCase @Inject constructor(
    private val repository: WakeUpAlarmRepository,
    private val scheduler: WakeUpScheduler,
) {
    suspend fun setTimeAndEnable(time: TimeOfDay, qrPayload: String) {
        require(qrPayload.isNotEmpty()) { "qrPayload requerido para activar despertador" }
        val current = repository.get()
        val updated = WakeUpAlarm(
            id = current.id,
            stageOneTime = time,
            gapMinutes = current.gapMinutes,
            qrPayload = qrPayload,
            isEnabled = true,
        )
        repository.upsert(updated)
        scheduler.scheduleAlarm(updated)
    }

    suspend fun changeTime(time: TimeOfDay) {
        val current = repository.get()
        if (!current.isEnabled) {
            // Sin QR no se puede activar; solo persistimos la nueva hora
            // sin programar. Si el user luego registra QR, se activa.
            repository.upsert(current.copy(stageOneTime = time))
            return
        }
        val updated = current.copy(stageOneTime = time)
        repository.upsert(updated)
        scheduler.scheduleAlarm(updated)
    }

    suspend fun disable() {
        repository.disable()
        scheduler.cancelAlarm()
    }
}
