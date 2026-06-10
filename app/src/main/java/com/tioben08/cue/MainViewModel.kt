package com.tioben08.cue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.onboarding.OnboardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    onboardingRepository: OnboardingRepository,
) : ViewModel() {

    /** null = aún cargando, true/false = decisión tomada. */
    val onboardingCompleted: StateFlow<Boolean?> = onboardingRepository.observeState()
        .map<_, Boolean?> { it.isCompleted }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )
}
