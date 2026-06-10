package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.onboarding.OnboardingRepository
import javax.inject.Inject

/**
 * Marca el onboarding como completado. Tras esto, la app abre directamente
 * en "Ahora" en futuros arranques (FR-037).
 */
class CompleteOnboardingUseCase @Inject constructor(
    private val onboardingRepository: OnboardingRepository,
) {
    suspend fun execute() {
        onboardingRepository.markCompleted()
    }
}
