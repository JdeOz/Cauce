package com.tioben08.cue.data.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.domain.usecases.ReprogramAllAlarmsUseCase
import com.tioben08.cue.domain.usecases.ReprogramWakeUpAlarmUseCase
import com.tioben08.cue.domain.usecases.ResumeRoutineAfterBootUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Recovery post-reboot (ADR-016, FR-021/FR-021a).
 *
 * `directBootAware=true` para correr pre-unlock — fundamental para que la
 * rutina matutina no se pierda si el usuario prende el dispositivo y aún no
 * desbloqueó.
 *
 * Recibe tanto `BOOT_COMPLETED` (post-unlock) como `LOCKED_BOOT_COMPLETED`
 * (pre-unlock); en directBoot mode, Room está disponible porque se construyó
 * sobre `createDeviceProtectedStorageContext()` (ver `CauceDatabase`).
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject lateinit var resumeRoutineAfterBoot: ResumeRoutineAfterBootUseCase
    @Inject lateinit var reprogramAllAlarms: ReprogramAllAlarmsUseCase
    @Inject lateinit var reprogramWakeUpAlarm: ReprogramWakeUpAlarmUseCase

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                scope.launch {
                    try {
                        // 1. Reanudar rutina activa si <2h, abandonarla si >2h.
                        val outcome = resumeRoutineAfterBoot.execute()
                        if (outcome is ResumeRoutineAfterBootUseCase.Outcome.Resume) {
                            val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
                                action = AlarmActions.ACTION_RING
                                putExtra(AlarmActions.EXTRA_ROUTINE_ID, outcome.routineIdValue)
                            }
                            ContextCompat.startForegroundService(context, serviceIntent)
                        }
                        // 2. Reprogramar todas las alarmas activas.
                        reprogramAllAlarms.execute()
                        // 3. T047 (feature 004): reprogramar el despertador si estaba activo.
                        reprogramWakeUpAlarm.execute()
                    } catch (t: Throwable) {
                        Log.e(TAG, "Boot recovery falló", t)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            else -> Unit
        }
    }

    private companion object {
        const val TAG = "BootCompletedReceiver"
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
