package com.tioben08.cue.domain.onboarding

import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    fun observeState(): Flow<OnboardingState>
    suspend fun markCompleted()
}
