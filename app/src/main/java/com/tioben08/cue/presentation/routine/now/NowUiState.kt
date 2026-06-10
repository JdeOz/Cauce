package com.tioben08.cue.presentation.routine.now

import com.tioben08.cue.domain.usecases.NowState

/**
 * UI state de la pantalla "Ahora". El ViewModel envuelve `NowState` del dominio
 * con un wrapper para diferenciar el estado inicial de carga.
 */
sealed interface NowUiState {
    data object Loading : NowUiState
    data class Ready(val state: NowState) : NowUiState
}
