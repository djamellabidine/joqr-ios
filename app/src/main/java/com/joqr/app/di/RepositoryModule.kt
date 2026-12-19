// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.di

import com.joqr.app.data.qr.QrDecoder
import com.joqr.app.data.qr.ZxingQrDecoder
import com.joqr.app.data.repository.DesignRepositoryImpl
import com.joqr.app.data.repository.ScanRepositoryImpl
import com.joqr.app.data.repository.SettingsRepositoryImpl
import com.joqr.app.domain.repository.DesignRepository
import com.joqr.app.domain.repository.ScanRepository
import com.joqr.app.domain.repository.SettingsRepository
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
    abstract fun bindDesignRepository(impl: DesignRepositoryImpl): DesignRepository

    @Binds
    @Singleton
    abstract fun bindScanRepository(impl: ScanRepositoryImpl): ScanRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindQrDecoder(impl: ZxingQrDecoder): QrDecoder
}
