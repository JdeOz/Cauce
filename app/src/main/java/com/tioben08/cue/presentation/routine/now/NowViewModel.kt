package com.tioben08.cue.presentation.routine.now

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.usecases.GetNowStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class NowViewModel @Inject constructor(
    getNowState: GetNowStateUseCase,
) : ViewModel() {

    val uiState: StateFlow<NowUiState> = getNowState.observe()
        .map { NowUiState.Ready(it) as NowUiState }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NowUiState.Loading,
        )
}
