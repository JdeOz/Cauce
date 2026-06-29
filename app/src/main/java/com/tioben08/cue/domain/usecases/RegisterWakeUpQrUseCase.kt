package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import javax.inject.Inject

/**
 * Cambia el QR del despertador (sin tocar hora ni isEnabled).
 * Si el despertador estaba enabled, reprograma para que el cambio quede vigente.
 */
class RegisterWakeUpQrUseCase @Inject constructor(
    private val repository: WakeUpAlarmRepository,
    private val scheduler: WakeUpScheduler,
) {
    suspend fun execute(qrPayload: String) {
        require(qrPayload.isNotEmpty()) { "qrPayload no puede ser vacío" }
        val current = repository.get()
        // Si estaba disabled, activarlo con el nuevo QR; si estaba enabled,
        // solo reemplazar el QR.
        val updated = current.copy(qrPayload = qrPayload, isEnabled = true)
        repository.upsert(updated)
        scheduler.scheduleAlarm(updated)
    }
}
