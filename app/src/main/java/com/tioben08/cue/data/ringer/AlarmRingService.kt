package com.tioben08.cue.data.ringer

import android.app.ActivityOptions
import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import com.tioben08.cue.MainActivity
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.data.notifications.OverlapNotifications
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.data.scheduler.OverlapTimeoutWorker
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.usecases.CompleteRoutineUseCase
import com.tioben08.cue.domain.usecases.StartRoutineUseCase
import com.tioben08.cue.presentation.routine.run.RoutineRunActivity
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground service que sostiene el ciclo de una rutina activa.
 *
 * Flujo (feature 002):
 * 1. `AlarmTriggerReceiver` dispara `ACTION_RING` con `EXTRA_ROUTINE_ID`.
 * 2. Service inicia foreground con notif persistente (`RoutineForegroundNotification`).
 * 3. `StartRoutineUseCase` crea la ejecución en Room (Running o WaitingTurn).
 * 4. Si quedó Running: lanza `RoutineRunActivity` con BAL opt-in, reproduce
 *    audio + vibra, mantiene wake lock, y actualiza la notif cada 60s.
 * 5. Cuando la ejecución activa pasa a no-Running (Completed/Abandoned/null),
 *    el service se detiene a sí mismo.
 *
 * El path legacy de feature 001 (`ACTION_RING` sin `EXTRA_ROUTINE_ID`) se
 * mantiene degradado: suena y abre `MainActivity` (no más AlarmRingActivity).
 */
@AndroidEntryPoint
class AlarmRingService : Service() {

    @Inject lateinit var alarmRinger: AlarmRinger
    @Inject lateinit var vibrator: Vibrator
    @Inject lateinit var powerManager: PowerManager
    @Inject lateinit var notificationBuilder: RoutineForegroundNotification
    @Inject lateinit var wakeUpNotificationBuilder: WakeUpNotification
    @Inject lateinit var executionRepository: ExecutionRepository
    @Inject lateinit var routineRepository: RoutineRepository
    @Inject lateinit var startRoutineUseCase: StartRoutineUseCase
    @Inject lateinit var completeRoutineUseCase: CompleteRoutineUseCase
    @Inject lateinit var clock: ClockProvider
    @Inject lateinit var workManager: WorkManager
    @Inject lateinit var overlapNotifications: OverlapNotifications

    private var wakeLock: PowerManager.WakeLock? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observerJob: Job? = null

    // Mientras es true: la notif usa canal HIGH + FSI para mantener viable el
    // launch full-screen sobre lock screen (Android 15+ BAL_BLOCK fix).
    // Pasa a false cuando ACTION_SILENCE silencia el audio.
    @Volatile private var cueIsRinging: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AlarmActions.ACTION_RING -> handleRing(intent)
            AlarmActions.ACTION_SILENCE -> handleSilence()
            AlarmActions.ACTION_DISMISS -> handleDismiss()
            AlarmActions.ACTION_ENSURE_VISIBLE -> handleEnsureVisible()
            else -> handleDismiss()
        }
        return START_NOT_STICKY
    }

    /**
     * T050: relanza la activity full-screen del cue actual. Se invoca
     * desde el `onStop` de la activity cuando el user la cierra sin dismiss
     * explícito (back/home/swipe). El FGS tiene BAL opt-in vía
     * `MODE_BACKGROUND_ACTIVITY_START_ALLOWED`.
     */
    private fun handleEnsureVisible() {
        val cue = _currentCue.value ?: return
        val activityClass = when (cue) {
            is CueType.Routine -> RoutineRunActivity::class.java
            CueType.WakeUpStageOne ->
                com.tioben08.cue.presentation.wakeup.WakeUpStageOneActivity::class.java
            CueType.WakeUpStageTwo ->
                com.tioben08.cue.presentation.wakeup.WakeUpStageTwoActivity::class.java
        }
        launchActivity(Intent(this, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
    }

    private fun handleRing(intent: Intent) {
        // Feature 004: si viene EXTRA_WAKEUP_STAGE_TWO mientras el service ya
        // está corriendo (por ej. etapa 1 sigue sonando), debemos resetear y
        // arrancar etapa 2 — la etapa 2 toma prioridad sobre la 1.
        val wakeUpStage = intent.getStringExtra(AlarmActions.EXTRA_WAKEUP_STAGE)
        if (isRunningInternal) {
            if (wakeUpStage == AlarmActions.WAKEUP_STAGE_TWO) {
                // Reset: silencia audio/vibración pero NO mata el FGS — vamos
                // a reusar el FGS con la notif de etapa 2 a continuación.
                runCatching { alarmRinger.stop() }
                runCatching { vibrator.cancel() }
                runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
                wakeLock = null
                observerJob?.cancel()
                observerJob = null
                isRunningInternal = false
                cueIsRinging = false
                // Fall through al flujo normal de abajo para arrancar etapa 2.
            } else {
                // Cualquier otro RING entrante con el service corriendo: ignorar.
                return
            }
        }
        isRunningInternal = true
        cueIsRinging = true

        if (wakeUpStage != null) {
            _currentCue.value = if (wakeUpStage == AlarmActions.WAKEUP_STAGE_TWO) {
                CueType.WakeUpStageTwo
            } else {
                CueType.WakeUpStageOne
            }
            handleWakeUpRing(wakeUpStage)
            return
        }

        val routineIdValue = intent.getLongExtra(AlarmActions.EXTRA_ROUTINE_ID, -1L)
        val isRoutineFlow = routineIdValue >= 0L
        _currentCue.value = if (isRoutineFlow) CueType.Routine(routineIdValue) else null

        // Arrancamos foreground con una notif inicial mínima — la primera
        // emisión del repo la sustituirá por la versión completa con timer.
        startForeground(
            RoutineForegroundNotification.NOTIFICATION_ID,
            buildInitialNotification(intent.getStringExtra(AlarmActions.EXTRA_ALARM_LABEL).orEmpty()),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED,
        )

        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKE_LOCK_TAG,
        ).apply { acquire(WAKE_LOCK_TIMEOUT_MS) }

        alarmRinger.start()
        vibrator.vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(800L, 400L),
                intArrayOf(255, 0),
                0,
            )
        )

        if (isRoutineFlow) {
            startRoutineFlow(RoutineId(routineIdValue))
        } else {
            // Legacy degradado: solo abre MainActivity.
            launchActivity(Intent(this, MainActivity::class.java))
        }
    }

    /**
     * Feature 004: despertador. Ambas etapas son full-screen con audio +
     * vibración. La diferencia entre ellas es el método de apagado:
     *
     * - StageOne: pantalla con botón "Apagar" simple. Apaga audio + vibración.
     *   La etapa 2 SIGUE programada en AlarmManager.
     * - StageTwo: pantalla con visor QR. Solo el QR registrado (o emergencia
     *   tras 60s) apaga.
     */
    private fun handleWakeUpRing(stage: String) {
        // FGS arranca con notif del canal correspondiente (ambos canales
        // tienen FSI configurado).
        startForeground(
            RoutineForegroundNotification.NOTIFICATION_ID,
            wakeUpNotificationBuilder.build(this, stage),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED,
        )

        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKE_LOCK_TAG,
        ).apply { acquire(WAKE_LOCK_TIMEOUT_MS) }

        alarmRinger.start()
        vibrator.vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(800L, 400L),
                intArrayOf(255, 0),
                0,
            )
        )

        // Lanza la activity correspondiente a la etapa. El FSI de la notif
        // también la abre — esto es respaldo BAL opt-in.
        val activityClass = if (stage == AlarmActions.WAKEUP_STAGE_ONE) {
            com.tioben08.cue.presentation.wakeup.WakeUpStageOneActivity::class.java
        } else {
            com.tioben08.cue.presentation.wakeup.WakeUpStageTwoActivity::class.java
        }
        launchActivity(Intent(this, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        })
    }

    private fun startRoutineFlow(routineId: RoutineId) {
        serviceScope.launch {
            // 1. Crear la ejecución (Running o WaitingTurn).
            val outcome = startRoutineUseCase.execute(routineId, clock.now())

            when (outcome) {
                is StartRoutineUseCase.Outcome.Started -> {
                    // 2. Lanzar RoutineRunActivity con BAL opt-in.
                    val activityIntent = Intent(this@AlarmRingService, RoutineRunActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    launchActivity(activityIntent)

                    // 3. Observar el estado activo. Cuando deja de ser Running,
                    //    paramos el service.
                    observerJob = launch {
                        executionRepository.observeActiveExecution().collectLatest { snapshot ->
                            if (snapshot == null) {
                                // Rutina terminó. Dispatcha handover si hay WaitingTurn.
                                val handover = completeRoutineUseCase.dispatchHandover()
                                if (handover != null) {
                                    // Lanza otra Activity para la nueva rutina.
                                    overlapNotifications.clearWaiting(handover.routineId.value)
                                    val activityIntent = Intent(
                                        this@AlarmRingService,
                                        RoutineRunActivity::class.java,
                                    ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                                    launchActivity(activityIntent)
                                    // El service sigue vivo; el siguiente snapshot que
                                    // emite el flow ya es la rutina nueva.
                                    return@collectLatest
                                }
                                stopSelfCleanly()
                                return@collectLatest
                            }
                            val notif = notificationBuilder.build(
                                this@AlarmRingService,
                                snapshot,
                                withFullScreenIntent = cueIsRinging,
                            )
                            updateNotification(notif)
                        }
                    }

                    // 4. Tick para refrescar la notif cada 60s con el nuevo `remaining`.
                    launch {
                        while (isRunningInternal) {
                            delay(60_000L)
                            val snap = executionRepository.getActiveExecution() ?: continue
                            updateNotification(notificationBuilder.build(this@AlarmRingService, snap))
                        }
                    }
                }
                is StartRoutineUseCase.Outcome.Waiting -> {
                    // Notif silenciosa + programa worker para timeout 30min (ADR-017).
                    val routine = routineRepository.getRoutine(routineId)
                    if (routine != null) overlapNotifications.showWaiting(routine)
                    scheduleOverlapTimeoutWorker(outcome.executionId.value)
                    // El service se detiene: no abrimos pantalla. El handover lo
                    // dispatcha CompleteRoutineUseCase.dispatchHandover() cuando
                    // la rutina anterior pase a Completed/Abandoned.
                    stopSelfCleanly()
                }
            }
        }
    }

    private fun scheduleOverlapTimeoutWorker(executionIdValue: Long) {
        val work = OneTimeWorkRequestBuilder<OverlapTimeoutWorker>()
            .setInputData(workDataOf(OverlapTimeoutWorker.KEY_EXECUTION_ID to executionIdValue))
            .setInitialDelay(30L, TimeUnit.MINUTES)
            .addTag("${OverlapTimeoutWorker.TAG_PREFIX}$executionIdValue")
            .build()
        workManager.enqueue(work)
    }

    private fun launchActivity(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val balBundle = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
            .toBundle()
        startActivity(intent, balBundle)
    }

    /**
     * Apaga el cue sin matar el service. La notificación persistente sigue,
     * el observer de pasos sigue, la rutina sigue avanzando — solo cesa el
     * audio + vibración + wake lock. Idempotente: llamar dos veces no rompe.
     */
    private fun handleSilence() {
        cueIsRinging = false
        runCatching { alarmRinger.stop() }
        runCatching { vibrator.cancel() }
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
    }

    private fun handleDismiss() {
        stopSelfCleanly()
    }

    private fun stopSelfCleanly() {
        releaseResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseResources()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun releaseResources() {
        isRunningInternal = false
        _currentCue.value = null
        observerJob?.cancel()
        observerJob = null
        runCatching { alarmRinger.stop() }
        runCatching { vibrator.cancel() }
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
    }

    private fun buildInitialNotification(label: String): Notification {
        val openActivityPi = PendingIntents.activity(
            context = this,
            requestCode = NOTIF_REQUEST_CODE,
            intent = Intent(this, RoutineRunActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        // Feature 003 fix: canal HIGH + setFullScreenIntent para que Android
        // 15+ permita lanzar la activity sobre lock screen bypaseando
        // BAL_BLOCK. Sin esto, el cue suena pero la pantalla full-screen
        // nunca aparece (caso real reportado por el user en POCO F5).
        return androidx.core.app.NotificationCompat.Builder(
            this,
            com.tioben08.cue.CueApplication.CHANNEL_ROUTINES_CUE_RINGING,
        )
            .setSmallIcon(com.tioben08.cue.R.drawable.ic_launcher_foreground)
            .setContentTitle(label.ifBlank { "Cauce" })
            .setContentText("Iniciando…")
            .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(true)
            .setSound(null)
            .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openActivityPi)
            .setFullScreenIntent(openActivityPi, true)
            .build()
    }

    private fun updateNotification(notif: Notification) {
        val nm = getSystemService(android.app.NotificationManager::class.java)
        nm.notify(RoutineForegroundNotification.NOTIFICATION_ID, notif)
    }

    companion object {
        @Volatile private var isRunningInternal: Boolean = false
        val isRunning: Boolean get() = isRunningInternal

        /**
         * T048: qué tipo de cue está corriendo AHORA. `null` = idle.
         *
         * Se publica desde `handleRing` (setea el tipo antes de arrancar el
         * FGS) y se limpia en `releaseResources`/`handleSilence`. La UI
         * (NowScreen banner, T049) lo observa para saber si mostrar
         * "🚨 Alarma sonando" y qué activity relanzar al tocar.
         */
        private val _currentCue = MutableStateFlow<CueType?>(null)
        val currentCue: StateFlow<CueType?> = _currentCue.asStateFlow()

        private const val NOTIF_REQUEST_CODE = 1
        private const val WAKE_LOCK_TAG = "Cauce:RoutineRing"
        private const val WAKE_LOCK_TIMEOUT_MS: Long = 2 * 60 * 60 * 1000L  // 2h matches FR-020 timeout
    }
}

/**
 * T048: tipos de cue que puede sostener el AlarmRingService. Publicado en
 * `AlarmRingService.currentCue` para que la UI (NowScreen banner) sepa qué
 * activity relanzar cuando el user toca el banner.
 */
sealed interface CueType {
    /** Rutina normal (feature 002). Lleva el id para relanzar RoutineRunActivity con contexto. */
    data class Routine(val routineIdValue: Long) : CueType
    /** Etapa 1 del despertador — full-screen con botón "Apagar". */
    data object WakeUpStageOne : CueType
    /** Etapa 2 del despertador — full-screen con visor QR. */
    data object WakeUpStageTwo : CueType
}
