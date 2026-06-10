package com.tioben08.cue.presentation.routine.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.usecases.GetEnabledRoutinesForTodayUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class DayTimelineViewModel @Inject constructor(
    getEnabledRoutinesForToday: GetEnabledRoutinesForTodayUseCase,
) : ViewModel() {

    val snapshot: StateFlow<GetEnabledRoutinesForTodayUseCase.DaySnapshot> =
        getEnabledRoutinesForToday.observe().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GetEnabledRoutinesForTodayUseCase.DaySnapshot(
                routines = emptyList(),
                nowMinutesFromMidnight = 0,
            ),
        )
}
