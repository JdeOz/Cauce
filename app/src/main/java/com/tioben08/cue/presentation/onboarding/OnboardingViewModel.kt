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

    fun goNext() {
        _step.value = when (_step.value) {
            OnboardingStep.Welcome -> OnboardingStep.Permissions
            OnboardingStep.Permissions -> OnboardingStep.HyperOs
            OnboardingStep.HyperOs -> OnboardingStep.StartSmall
            OnboardingStep.StartSmall -> OnboardingStep.StartSmall
        }
    }

    /** Retorna true si pudo retroceder, false si ya estaba en el primer slide. */
    fun goBack(): Boolean {
        val previous = when (_step.value) {
            OnboardingStep.Welcome -> null
            OnboardingStep.Permissions -> OnboardingStep.Welcome
            OnboardingStep.HyperOs -> OnboardingStep.Permissions
            OnboardingStep.StartSmall -> OnboardingStep.HyperOs
        }
        return if (previous != null) {
            _step.value = previous
            true
        } else false
    }

    fun jumpTo(step: OnboardingStep) {
        _step.value = step
    }

    fun finish(onComplete: () -> Unit) {
        viewModelScope.launch {
            completeOnboarding.execute()
            onComplete()
        }
    }
}

enum class OnboardingStep { Welcome, Permissions, HyperOs, StartSmall }
