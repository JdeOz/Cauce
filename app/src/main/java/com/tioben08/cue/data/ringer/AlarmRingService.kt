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
import androidx.core.app.NotificationCompat
import com.tioben08.cue.CueApplication
import com.tioben08.cue.R
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.presentation.alarm.ring.AlarmRingActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmRingService : Service() {

    @Inject lateinit var alarmRinger: AlarmRinger
    @Inject lateinit var vibrator: Vibrator
    @Inject lateinit var powerManager: PowerManager

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AlarmActions.ACTION_RING -> handleRing(intent)
            AlarmActions.ACTION_DISMISS -> handleDismiss()
            else -> handleDismiss()
        }
        return START_NOT_STICKY
    }

    private fun handleRing(intent: Intent) {
        if (isRunningInternal) return
        isRunningInternal = true

        val label = intent.getStringExtra(AlarmActions.EXTRA_ALARM_LABEL)
            ?: AlarmActions.DEFAULT_LABEL
        val dismissKind = intent.getStringExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND)
            ?: AlarmActions.DEFAULT_DISMISS_METHOD_KIND

        startForeground(
            NOTIF_ID,
            buildNotification(label),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED,
        )

        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKE_LOCK_TAG,
        ).apply { acquire(WAKE_LOCK_TIMEOUT_MS) }

        alarmRinger.start()

        val effect = VibrationEffect.createWaveform(
            longArrayOf(800L, 400L),
            intArrayOf(255, 0),
            0,
        )
        vibrator.vibrate(effect)

        val activityIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(AlarmActions.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, dismissKind)
        }
        val balBundle = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
            .toBundle()
        startActivity(activityIntent, balBundle)
    }

    private fun handleDismiss() {
        releaseResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseResources()
        super.onDestroy()
    }

    private fun releaseResources() {
        isRunningInternal = false
        runCatching { alarmRinger.stop() }
        runCatching { vibrator.cancel() }
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
    }

    private fun buildNotification(label: String): Notification {
        val openActivityPi = PendingIntents.activity(
            context = this,
            requestCode = NOTIF_REQUEST_CODE,
            intent = Intent(this, AlarmRingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return NotificationCompat.Builder(this, CueApplication.CHANNEL_ALARM_RING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(label)
            .setContentText("Sonando")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSound(null)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openActivityPi)
            .build()
    }

    companion object {
        @Volatile private var isRunningInternal: Boolean = false
        val isRunning: Boolean get() = isRunningInternal

        private const val NOTIF_ID = 1001
        private const val NOTIF_REQUEST_CODE = 1
        private const val WAKE_LOCK_TAG = "Cue:AlarmRing"

        /**
         * Timeout máximo del WakeLock — protección de seguridad para que un bug en
         * el cleanup no deje el lock pegado consumiendo batería. 30 minutos es
         * generoso para alarmas reales (el usuario casi siempre la apaga antes);
         * más allá de eso, el cleanup defensivo del sistema toma sobre.
         */
        private const val WAKE_LOCK_TIMEOUT_MS: Long = 30 * 60 * 1000L
    }
}
