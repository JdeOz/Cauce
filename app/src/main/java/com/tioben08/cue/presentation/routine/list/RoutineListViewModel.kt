package com.tioben08.cue.presentation.routine.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.routine.RoutineWithEnabled
import com.tioben08.cue.domain.usecases.ToggleRoutineEnabledUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoutineListViewModel @Inject constructor(
    routineRepository: RoutineRepository,
    private val toggleRoutineEnabled: ToggleRoutineEnabledUseCase,
) : ViewModel() {

    val routines: StateFlow<List<RoutineWithEnabled>> = routineRepository.observeAllRoutines()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun onToggle(routineId: RoutineId, enabled: Boolean) {
        viewModelScope.launch {
            toggleRoutineEnabled.execute(routineId, enabled)
        }
    }
}
