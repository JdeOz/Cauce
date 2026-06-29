package com.tioben08.cue.di

import com.tioben08.cue.data.wakeup.WakeUpAlarmRepositoryImpl
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WakeUpBindsModule {
    @Binds
    @Singleton
    abstract fun bindWakeUpAlarmRepository(impl: WakeUpAlarmRepositoryImpl): WakeUpAlarmRepository
}
