package com.tioben08.cue.domain.usecases

import android.util.Log
import com.tioben08.cue.data.onboarding.db.OnboardingStateDao
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import javax.inject.Inject

/**
 * Feature 004 — Migración one-shot que mueve el QR de la rutina Matutina
 * (si lo tenía configurado en feature 003) al nuevo despertador.
 *
 * Se invoca desde CueApplication.onCreate en una coroutine background, con
 * guard `wake_up_migration_done` para idempotencia.
 *
 * Comportamiento:
 * - Si Matutina (id=1) tiene requires_qr=true → copia qr_payload al
 *   despertador, fija hora 7:45 default, isEnabled=true. Quita el QR de
 *   Matutina (vuelve a ButtonTap).
 * - Si Matutina no tenía QR → no hace nada (despertador queda disabled,
 *   el user lo configura manualmente).
 * - Marca `wake_up_migration_done=true` para no volver a correr.
 */
class InitializeWakeUpAlarmFromLegacyUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val wakeUpAlarmRepository: WakeUpAlarmRepository,
    private val wakeUpScheduler: WakeUpScheduler,
    private val onboardingStateDao: OnboardingStateDao,
) {
    suspend fun executeIfNeeded() {
        val state = onboardingStateDao.get()
        if (state == null) {
            // Aún no se completó onboarding — no hay nada que migrar.
            return
        }
        if (state.wakeUpMigrationDone) return

        val matutina = routineRepository.getRoutine(RoutineId(1L))
        if (matutina?.requiresQr == true && !matutina.qrPayload.isNullOrEmpty()) {
            try {
                val payload = matutina.qrPayload
                val newAlarm = WakeUpAlarm(
                    stageOneTime = TimeOfDay(7, 45),
                    qrPayload = payload,
                    isEnabled = true,
                )
                wakeUpAlarmRepository.upsert(newAlarm)
                wakeUpScheduler.scheduleAlarm(newAlarm)
                routineRepository.setQrRequirement(matutina.id, false, null)
                Log.i(TAG, "Migración wake-up: QR movido de Matutina al despertador.")
            } catch (e: Exception) {
                Log.w(TAG, "Migración wake-up falló (no crítica)", e)
            }
        } else {
            Log.d(TAG, "Migración wake-up: nada que migrar (Matutina sin QR).")
        }
        onboardingStateDao.markWakeUpMigrationDone()
    }

    private companion object {
        const val TAG = "WakeUpMigration"
    }
}
