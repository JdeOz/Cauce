package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import javax.inject.Inject

/**
 * Reprograma el despertador (feature 004) contra AlarmManager según lo que
 * dice el repositorio ahora mismo. Idempotente: `scheduleAlarm` cancela las
 * dos etapas previas antes de programar las nuevas, y si `!isEnabled` solo
 * cancela.
 *
 * Se invoca en:
 *  - `CueApplication.onCreate` (T046): cubre desincronización DB ↔ AlarmManager
 *    tras force-stop, tras update, o primera apertura.
 *  - `BootCompletedReceiver` (T047): tras reboot, reprograma si estaba activo.
 *  - Tras cada `WakeUpAlarmRepository.upsert` desde presentation (ya existente).
 */
class ReprogramWakeUpAlarmUseCase @Inject constructor(
    private val repository: WakeUpAlarmRepository,
    private val scheduler: WakeUpScheduler,
) {
    suspend fun execute() {
        scheduler.scheduleAlarm(repository.get())
    }
}
