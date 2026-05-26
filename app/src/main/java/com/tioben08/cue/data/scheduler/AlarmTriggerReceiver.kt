package com.tioben08.cue.data.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.tioben08.cue.data.ringer.AlarmRingService

class AlarmTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmActions.ACTION_TRIGGER_ALARM) return

        if (AlarmRingService.isRunning) {
            Log.d(TAG, "Alarm already ringing — ignoring duplicate trigger")
            return
        }

        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_RING
            intent.getStringExtra(AlarmActions.EXTRA_ALARM_LABEL)?.let {
                putExtra(AlarmActions.EXTRA_ALARM_LABEL, it)
            }
            intent.getStringExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND)?.let {
                putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, it)
            }
        }
        context.startForegroundService(serviceIntent)
    }

    private companion object {
        const val TAG = "AlarmTriggerReceiver"
    }
}
