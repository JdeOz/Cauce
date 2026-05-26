package com.tioben08.cue.di

import com.tioben08.cue.data.permissions.AndroidHyperOsPermissionsAck
import com.tioben08.cue.data.permissions.AndroidPermissionVerifier
import com.tioben08.cue.data.permissions.PermissionVerifier
import com.tioben08.cue.domain.permissions.HyperOsPermissionsAck
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PermissionsModule {

    @Binds
    @Singleton
    abstract fun bindHyperOsPermissionsAck(
        impl: AndroidHyperOsPermissionsAck,
    ): HyperOsPermissionsAck

    @Binds
    @Singleton
    abstract fun bindPermissionVerifier(
        impl: AndroidPermissionVerifier,
    ): PermissionVerifier
}
