package com.tioben08.cue.presentation.routine.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.usecases.RegisterQrForRoutineUseCase
import com.tioben08.cue.domain.usecases.RemoveQrFromRoutineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

const val DETAIL_ROUTINE_ID_KEY = "routineId"

@HiltViewModel
class RoutineDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val registerQrForRoutine: RegisterQrForRoutineUseCase,
    private val removeQrFromRoutine: RemoveQrFromRoutineUseCase,
) : ViewModel() {

    private val routineIdValue: Long = checkNotNull(savedStateHandle.get<Long>(DETAIL_ROUTINE_ID_KEY)) {
        "RoutineDetail debe recibir $DETAIL_ROUTINE_ID_KEY: Long en SavedStateHandle."
    }

    private val _routine = MutableStateFlow<Routine?>(null)
    val routine: StateFlow<Routine?> = _routine.asStateFlow()

    // Feature 003 US2 — controla si el dialog de registro QR está abierto.
    private val _showQrRegisterDialog = MutableStateFlow(false)
    val showQrRegisterDialog: StateFlow<Boolean> = _showQrRegisterDialog.asStateFlow()

    init {
        viewModelScope.launch {
            _routine.value = routineRepository.getRoutine(RoutineId(routineIdValue))
        }
    }

    /**
     * El usuario tocó el toggle "Requerir QR para apagar".
     * - turnOn=true: abre el dialog (que pedirá permiso de cámara y escaneará).
     * - turnOn=false: desactiva inmediatamente sin diálogo.
     */
    fun onToggleQrRequested(turnOn: Boolean) {
        if (turnOn) {
            _showQrRegisterDialog.value = true
        } else {
            viewModelScope.launch {
                removeQrFromRoutine.execute(RoutineId(routineIdValue))
                reloadRoutine()
            }
        }
    }

    /** El usuario confirma el QR escaneado en el dialog. Persiste y cierra. */
    fun onQrRegistered(payload: String) {
        viewModelScope.launch {
            registerQrForRoutine.execute(RoutineId(routineIdValue), payload)
            _showQrRegisterDialog.value = false
            reloadRoutine()
        }
    }

    /** El usuario cancela el dialog antes de escanear. */
    fun onQrRegisterDismissed() {
        _showQrRegisterDialog.value = false
    }

    /** El usuario tocó "Cambiar QR" estando ya con QR activo. Reabre dialog. */
    fun onChangeQrRequested() {
        _showQrRegisterDialog.value = true
    }

    private suspend fun reloadRoutine() {
        _routine.value = routineRepository.getRoutine(RoutineId(routineIdValue))
    }
}
