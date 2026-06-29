package com.tioben08.cue.presentation.wakeup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.usecases.ConfigureWakeUpAlarmUseCase
import com.tioben08.cue.domain.usecases.GetWakeUpAlarmUseCase
import com.tioben08.cue.domain.usecases.RegisterWakeUpQrUseCase
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WakeUpAlarmViewModel @Inject constructor(
    getWakeUpAlarm: GetWakeUpAlarmUseCase,
    private val configureWakeUpAlarm: ConfigureWakeUpAlarmUseCase,
    private val registerWakeUpQr: RegisterWakeUpQrUseCase,
) : ViewModel() {

    val alarm = getWakeUpAlarm.execute()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _showQrRegisterDialog = MutableStateFlow(false)
    val showQrRegisterDialog = _showQrRegisterDialog.asStateFlow()

    private val _showConfigDialog = MutableStateFlow(false)
    val showConfigDialog = _showConfigDialog.asStateFlow()

    fun onCardTap() {
        _showConfigDialog.value = true
    }

    fun onConfigDismissed() {
        _showConfigDialog.value = false
    }

    fun onToggleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val current = alarm.value
                if (current?.qrPayload.isNullOrEmpty()) {
                    // No hay QR registrado — abrir dialog para registrarlo
                    _showQrRegisterDialog.value = true
                } else {
                    configureWakeUpAlarm.setTimeAndEnable(current!!.stageOneTime, current.qrPayload!!)
                }
            } else {
                configureWakeUpAlarm.disable()
            }
        }
    }

    fun onTimeChanged(hour: Int, minute: Int) {
        viewModelScope.launch {
            configureWakeUpAlarm.changeTime(TimeOfDay(hour, minute))
        }
    }

    fun onChangeQrRequested() {
        _showQrRegisterDialog.value = true
    }

    fun onQrRegistered(payload: String) {
        viewModelScope.launch {
            registerWakeUpQr.execute(payload)
            _showQrRegisterDialog.value = false
        }
    }

    fun onQrRegisterDismissed() {
        _showQrRegisterDialog.value = false
    }
}
