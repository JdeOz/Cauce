package com.tioben08.cue.presentation.alarm.main

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    fun onTriggerPressed() {
        if (AlarmRingService.isRunning) return
        val intent = Intent(AlarmActions.ACTION_TRIGGER_ALARM).apply {
            setPackage(context.packageName)
            putExtra(AlarmActions.EXTRA_ALARM_LABEL, AlarmActions.DEFAULT_LABEL)
            putExtra(
                AlarmActions.EXTRA_DISMISS_METHOD_KIND,
                AlarmActions.DEFAULT_DISMISS_METHOD_KIND,
            )
        }
        context.sendBroadcast(intent)
    }
}
