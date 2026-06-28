package com.tioben08.cue.di

import com.tioben08.cue.data.qr.MlKitQrScanner
import com.tioben08.cue.domain.qr.QrScanner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class QrModule {
    @Binds
    @Singleton
    abstract fun bindQrScanner(impl: MlKitQrScanner): QrScanner
}
