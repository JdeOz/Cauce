package com.tioben08.cue.di

import com.tioben08.cue.data.execution.ExecutionRepositoryImpl
import com.tioben08.cue.data.onboarding.OnboardingRepositoryImpl
import com.tioben08.cue.data.routine.RoutineRepositoryImpl
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.onboarding.OnboardingRepository
import com.tioben08.cue.domain.routine.RoutineRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(impl: RoutineRepositoryImpl): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindExecutionRepository(impl: ExecutionRepositoryImpl): ExecutionRepository

    @Binds
    @Singleton
    abstract fun bindOnboardingRepository(impl: OnboardingRepositoryImpl): OnboardingRepository
}
