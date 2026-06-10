package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.onboarding.OnboardingRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CompleteOnboardingUseCaseTest {

    @Test fun `execute delegates markCompleted to repository`() = runTest {
        val repo = mockk<OnboardingRepository>(relaxed = true)
        CompleteOnboardingUseCase(repo).execute()
        coVerify(exactly = 1) { repo.markCompleted() }
    }
}
