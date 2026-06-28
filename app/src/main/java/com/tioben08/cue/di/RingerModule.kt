package com.tioben08.cue.di

import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import android.os.Vibrator
import android.os.VibratorManager
import com.tioben08.cue.data.ringer.AlarmSilencer
import com.tioben08.cue.domain.ringer.CueSilencer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RingerModule {

    @Provides
    @Singleton
    fun provideVibrator(@ApplicationContext context: Context): Vibrator =
        context.getSystemService(VibratorManager::class.java).defaultVibrator

    @Provides
    @Singleton
    fun providePowerManager(@ApplicationContext context: Context): PowerManager =
        context.getSystemService(PowerManager::class.java)

    @Provides
    @Singleton
    fun provideNotificationManager(@ApplicationContext context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RingerBindingsModule {
    @Binds
    @Singleton
    abstract fun bindCueSilencer(impl: AlarmSilencer): CueSilencer
}
