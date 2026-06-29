package com.tioben08.cue.di

import android.content.Context
import com.tioben08.cue.data.db.CauceDatabase
import com.tioben08.cue.data.execution.db.ExecutionDao
import com.tioben08.cue.data.onboarding.db.OnboardingStateDao
import com.tioben08.cue.data.routine.db.RoutineDao
import com.tioben08.cue.data.wakeup.db.WakeUpAlarmDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideCauceDatabase(@ApplicationContext context: Context): CauceDatabase =
        CauceDatabase.build(context)

    @Provides fun provideRoutineDao(db: CauceDatabase): RoutineDao = db.routineDao()
    @Provides fun provideExecutionDao(db: CauceDatabase): ExecutionDao = db.executionDao()
    @Provides fun provideOnboardingStateDao(db: CauceDatabase): OnboardingStateDao = db.onboardingStateDao()
    @Provides fun provideWakeUpAlarmDao(db: CauceDatabase): WakeUpAlarmDao = db.wakeUpAlarmDao()
}
