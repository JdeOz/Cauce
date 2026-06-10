package com.tioben08.cue.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.domain.usecases.CompleteOnboardingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val completeOnboarding: CompleteOnboardingUseCase,
) : ViewModel() {

    private val _step = MutableStateFlow(OnboardingStep.Welcome)
    val step: StateFlow<OnboardingStep> = _step.asStateFlow()

    private val _hyperOsAcknowledged = MutableStateFlow(false)
    val hyperOsAcknowledged: StateFlow<Boolean> = _hyperOsAcknowledged.asStateFlow()

    fun goToPermissions() { _step.value = OnboardingStep.Permissions }
    fun goToStartSmall() { _step.value = OnboardingStep.StartSmall }
    fun markHyperOsAcknowledged() { _hyperOsAcknowledged.value = true }

    fun finish(onComplete: () -> Unit) {
        viewModelScope.launch {
            completeOnboarding.execute()
            onComplete()
        }
    }
}

enum class OnboardingStep { Welcome, Permissions, StartSmall }
