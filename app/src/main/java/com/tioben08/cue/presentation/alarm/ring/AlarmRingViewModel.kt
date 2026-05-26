package com.tioben08.cue.presentation.alarm.ring

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.domain.alarm.DismissMethod
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

@HiltViewModel
class AlarmRingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    fun onUserDismissed(method: DismissMethod) {
        when (method) {
            is DismissMethod.ButtonTap -> dispatchDismiss()
        }
    }

    private fun dispatchDismiss() {
        val intent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_DISMISS
        }
        context.startService(intent)
    }
}
