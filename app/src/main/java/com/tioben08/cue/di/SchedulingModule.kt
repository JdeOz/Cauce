package com.tioben08.cue.di

import android.app.AlarmManager
import android.content.Context
import androidx.core.content.getSystemService
import androidx.work.WorkManager
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.data.scheduler.AndroidPostponedRingScheduler
import com.tioben08.cue.data.scheduler.AndroidStaleRoutineMonitor
import com.tioben08.cue.data.scheduler.AndroidWakeUpScheduler
import com.tioben08.cue.data.scheduling.AndroidRoutineScheduler
import com.tioben08.cue.data.time.SystemClockProvider
import com.tioben08.cue.domain.scheduling.PostponedRingScheduler
import com.tioben08.cue.domain.scheduling.RoutineScheduler
import com.tioben08.cue.domain.scheduling.StaleRoutineMonitor
import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SchedulingProvidesModule {

    @Provides
    @Singleton
    fun provideAlarmManager(@ApplicationContext context: Context): AlarmManager =
        requireNotNull(context.getSystemService<AlarmManager>()) {
            "AlarmManager no disponible — debería siempre estarlo en Android 14+."
        }

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SchedulingBindsModule {

    @Binds
    @Singleton
    abstract fun bindClockProvider(impl: SystemClockProvider): ClockProvider

    @Binds
    @Singleton
    abstract fun bindRoutineScheduler(impl: AndroidRoutineScheduler): RoutineScheduler

    @Binds
    @Singleton
    abstract fun bindPostponedRingScheduler(impl: AndroidPostponedRingScheduler): PostponedRingScheduler

    @Binds
    @Singleton
    abstract fun bindStaleRoutineMonitor(impl: AndroidStaleRoutineMonitor): StaleRoutineMonitor

    @Binds
    @Singleton
    abstract fun bindWakeUpScheduler(impl: AndroidWakeUpScheduler): WakeUpScheduler
}
