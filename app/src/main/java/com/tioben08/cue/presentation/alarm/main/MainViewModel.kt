package com.tioben08.cue.presentation.alarm.main

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _countdownSeconds = MutableStateFlow<Int?>(null)
    val countdownSeconds: StateFlow<Int?> = _countdownSeconds.asStateFlow()

    private var countdownJob: Job? = null

    fun onTriggerPressed() {
        if (countdownJob?.isActive == true) return
        if (AlarmRingService.isRunning) return

        countdownJob = viewModelScope.launch {
            for (i in COUNTDOWN_START downTo 1) {
                _countdownSeconds.value = i
                delay(1.seconds)
            }
            _countdownSeconds.value = null
            sendTriggerBroadcast()
        }
    }

    fun onCancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _countdownSeconds.value = null
    }

    private fun sendTriggerBroadcast() {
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

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val COUNTDOWN_START = 5
    }
}
