package com.tioben08.cue.data.wakeup

import com.tioben08.cue.data.wakeup.db.WakeUpAlarmDao
import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import com.tioben08.cue.domain.wakeup.WakeUpAlarmId
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WakeUpAlarmRepositoryImpl @Inject constructor(
    private val dao: WakeUpAlarmDao,
) : WakeUpAlarmRepository {

    override fun observe(): Flow<WakeUpAlarm> =
        dao.observe().map { entity -> entity?.toDomain() ?: DEFAULT_DISABLED }

    override suspend fun get(): WakeUpAlarm =
        dao.get()?.toDomain() ?: DEFAULT_DISABLED

    override suspend fun upsert(alarm: WakeUpAlarm) {
        require(alarm.id == WakeUpAlarmId.DEFAULT) {
            "Solo se permite UN despertador (id=DEFAULT). Recibido id=${alarm.id.value}."
        }
        dao.upsert(alarm.toEntity())
    }

    override suspend fun disable() {
        val current = get()
        // Construir una versión disabled manteniendo la hora (UX: si lo
        // reactiva, conserva su preferencia previa).
        upsert(
            WakeUpAlarm(
                id = current.id,
                stageOneTime = current.stageOneTime,
                gapMinutes = current.gapMinutes,
                qrPayload = null,
                isEnabled = false,
            )
        )
    }

    private companion object {
        // Si la tabla no existe aún (edge case durante migración en curso),
        // devolvemos un default disabled. La migración inserta su default row,
        // pero esta defensa cubre el primer arranque post-update.
        val DEFAULT_DISABLED = WakeUpAlarm(
            stageOneTime = TimeOfDay(7, 45),
            qrPayload = null,
            isEnabled = false,
        )
    }
}
