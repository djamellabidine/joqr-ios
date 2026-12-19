// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.di

import android.content.Context
import androidx.room.Room
import com.joqr.app.data.local.DesignDao
import com.joqr.app.data.local.JoQrDatabase
import com.joqr.app.data.local.ScanDao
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
    fun provideDatabase(@ApplicationContext context: Context): JoQrDatabase =
        Room.databaseBuilder(context, JoQrDatabase::class.java, "joqr.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideDesignDao(db: JoQrDatabase): DesignDao = db.designDao()

    @Provides
    fun provideScanDao(db: JoQrDatabase): ScanDao = db.scanDao()
}
