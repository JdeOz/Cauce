package com.tioben08.cue.data.onboarding

import com.tioben08.cue.data.onboarding.db.OnboardingStateDao
import com.tioben08.cue.data.onboarding.db.OnboardingStateEntity
import com.tioben08.cue.domain.onboarding.OnboardingRepository
import com.tioben08.cue.domain.onboarding.OnboardingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnboardingRepositoryImpl @Inject constructor(
    private val dao: OnboardingStateDao,
) : OnboardingRepository {

    override fun observeState(): Flow<OnboardingState> =
        dao.observeState().map { it.toDomain() }

    override suspend fun markCompleted() {
        dao.upsert(
            OnboardingStateEntity(
                id = 1,
                isCompleted = true,
                completedAt = System.currentTimeMillis(),
            )
        )
    }

    private fun OnboardingStateEntity?.toDomain(): OnboardingState =
        if (this == null) OnboardingState(isCompleted = false, completedAt = null)
        else OnboardingState(
            isCompleted = isCompleted,
            completedAt = completedAt?.let(Instant::ofEpochMilli),
        )
}
