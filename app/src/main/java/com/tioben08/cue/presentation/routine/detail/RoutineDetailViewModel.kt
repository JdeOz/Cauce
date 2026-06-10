package com.tioben08.cue.presentation.routine.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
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
) : ViewModel() {

    private val routineIdValue: Long = checkNotNull(savedStateHandle.get<Long>(DETAIL_ROUTINE_ID_KEY)) {
        "RoutineDetail debe recibir $DETAIL_ROUTINE_ID_KEY: Long en SavedStateHandle."
    }

    private val _routine = MutableStateFlow<Routine?>(null)
    val routine: StateFlow<Routine?> = _routine.asStateFlow()

    init {
        viewModelScope.launch {
            _routine.value = routineRepository.getRoutine(RoutineId(routineIdValue))
        }
    }
}
