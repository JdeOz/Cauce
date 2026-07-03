package com.tioben08.cue

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.usecases.InitializeWakeUpAlarmFromLegacyUseCase
import com.tioben08.cue.domain.usecases.ReprogramAllAlarmsUseCase
import com.tioben08.cue.domain.usecases.ReprogramWakeUpAlarmUseCase
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CueApplication : Application(), Configuration.Provider {

    @Inject lateinit var reprogramAllAlarms: ReprogramAllAlarmsUseCase
    @Inject lateinit var executionRepository: ExecutionRepository
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var initializeWakeUpAlarmFromLegacy: InitializeWakeUpAlarmFromLegacyUseCase
    @Inject lateinit var reprogramWakeUpAlarm: ReprogramWakeUpAlarmUseCase

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createAlarmRingChannel()
        createRoutineChannels()
        // Asegurar que las alarmas de las rutinas activadas estén programadas.
        // Cubre: primer install, recovery, reapertura. Idempotente con el
        // BootCompletedReceiver que también reprograma post-reboot.
        appScope.launch {
            // T101: purga ejecuciones de días anteriores (la app NO mantiene historial
            // en MVP — el día anterior no importa para la UI).
            runCatching { executionRepository.purgeOldExecutions() }
            runCatching { reprogramAllAlarms.execute() }
            // Feature 004: migra QR de Matutina al despertador si aplica (one-shot).
            runCatching { initializeWakeUpAlarmFromLegacy.executeIfNeeded() }
            // T046: reprograma el despertador contra AlarmManager (idempotente).
            // Resuelve desincronización DB ↔ AlarmManager tras force-stop u otros
            // eventos que dejan la DB "activada" pero sin PendingIntents.
            runCatching { reprogramWakeUpAlarm.execute() }
        }
    }

    /**
     * Canal legacy de feature 001. La notificación silenciosa del foreground
     * service mientras suena una alarma. En feature 002 el equivalente moderno
     * es `routines_running`, pero conservamos el canal legacy hasta que T041
     * (US1) reescriba el wiring del service.
     */
    private fun createAlarmRingChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ALARM_RING) != null) return

        val channel = NotificationChannel(
            CHANNEL_ALARM_RING,
            "Alarma activa",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Notificación silenciosa requerida por el sistema mientras la alarma está sonando."
            setSound(null, null)
            setBypassDnd(false)
            enableLights(false)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    /**
     * Canales de feature 002 (T027). Cuatro canales claros, separables por el
     * usuario en Ajustes:
     *
     *  - `routines_running`: notif persistente del foreground service mientras
     *    hay una rutina activa (ADR-018). IMPORTANCE_LOW.
     *  - `routines_prewarning`: pre-aviso 10 min antes (FR-009). IMPORTANCE_DEFAULT.
     *  - `routines_waiting`: rutina superpuesta esperando turno (ADR-017). IMPORTANCE_LOW.
     *  - `routines_lost`: rutina que no entró por superposición prolongada. IMPORTANCE_LOW.
     */
    private fun createRoutineChannels() {
        val nm = getSystemService(NotificationManager::class.java)

        // Canal HIGH para el momento del cue (audio sonando, full-screen
        // activity debe lanzarse). Sin sonido propio (el audio lo emite el
        // MediaPlayer aparte). Necesario para que setFullScreenIntent
        // saltee BAL_BLOCK en Android 15+.
        ensureChannel(
            nm,
            id = CHANNEL_ROUTINES_CUE_RINGING,
            nameRes = R.string.notif_channel_cue_ringing_name,
            descriptionRes = R.string.notif_channel_cue_ringing_description,
            importance = NotificationManager.IMPORTANCE_HIGH,
            silent = true,
        )
        // Feature 004: etapa 1 del despertador. HIGH para que suene heads-up
        // pero SIN FullScreenIntent (no abre pantalla completa, solo notif
        // visible con action button "Apagar"). El audio lo emite MediaPlayer
        // aparte; setSound(null) aquí para que el canal no duplique.
        ensureChannel(
            nm,
            id = CHANNEL_WAKE_UP_STAGE_ONE,
            nameRes = R.string.notif_channel_wake_up_stage_one_name,
            descriptionRes = R.string.notif_channel_wake_up_stage_one_description,
            importance = NotificationManager.IMPORTANCE_HIGH,
            silent = true,
        )
        ensureChannel(
            nm,
            id = CHANNEL_ROUTINES_RUNNING,
            nameRes = R.string.notif_channel_running_name,
            descriptionRes = R.string.notif_channel_running_description,
            importance = NotificationManager.IMPORTANCE_LOW,
            silent = true,
        )
        ensureChannel(
            nm,
            id = CHANNEL_ROUTINES_PREWARNING,
            nameRes = R.string.notif_channel_prewarning_name,
            descriptionRes = R.string.notif_channel_prewarning_description,
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            silent = false,
        )
        ensureChannel(
            nm,
            id = CHANNEL_ROUTINES_WAITING,
            nameRes = R.string.notif_channel_waiting_name,
            descriptionRes = R.string.notif_channel_waiting_description,
            importance = NotificationManager.IMPORTANCE_LOW,
            silent = true,
        )
        ensureChannel(
            nm,
            id = CHANNEL_ROUTINES_LOST,
            nameRes = R.string.notif_channel_lost_name,
            descriptionRes = R.string.notif_channel_lost_description,
            importance = NotificationManager.IMPORTANCE_LOW,
            silent = true,
        )
    }

    private fun ensureChannel(
        nm: NotificationManager,
        id: String,
        nameRes: Int,
        descriptionRes: Int,
        importance: Int,
        silent: Boolean,
    ) {
        if (nm.getNotificationChannel(id) != null) return
        val channel = NotificationChannel(id, getString(nameRes), importance).apply {
            description = getString(descriptionRes)
            if (silent) {
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
            }
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        // Legacy de feature 001
        const val CHANNEL_ALARM_RING = "alarm_ring_v2"

        // Feature 002 — canales nuevos
        const val CHANNEL_ROUTINES_RUNNING = "routines_running"
        // Feature 003 — canal HIGH para el cue ringing (FSI launch en Android 15+).
        const val CHANNEL_ROUTINES_CUE_RINGING = "routines_cue_ringing"
        // Feature 004 — canal HIGH sin FSI para etapa 1 del despertador.
        const val CHANNEL_WAKE_UP_STAGE_ONE = "wake_up_stage_one"
        const val CHANNEL_ROUTINES_PREWARNING = "routines_prewarning"
        const val CHANNEL_ROUTINES_WAITING = "routines_waiting"
        const val CHANNEL_ROUTINES_LOST = "routines_lost"
    }
}
