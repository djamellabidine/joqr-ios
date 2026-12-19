// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.domain.repository

import com.joqr.app.domain.model.Design
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.model.ScanRecord
import kotlinx.coroutines.flow.Flow

interface DesignRepository {
    fun observeDesigns(): Flow<List<Design>>
    fun observeFavorites(): Flow<List<Design>>
    suspend fun getDesign(id: Long): Design?
    suspend fun saveDesign(design: Design): Long
    suspend fun deleteDesign(design: Design)
    suspend fun deleteAllDesigns()
    suspend fun setFavorite(id: Long, favorite: Boolean)
    suspend fun duplicateDesign(id: Long): Long?
}

interface ScanRepository {
    fun observeHistory(): Flow<List<ScanRecord>>
    suspend fun add(record: ScanRecord)
    suspend fun delete(id: Long)
    suspend fun clear()
}

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val defaultSizeDp: Int = 280,
    val defaultErrorCorrection: ErrorCorrection = ErrorCorrection.M,
    val language: String = "system",
    val hapticsEnabled: Boolean = true
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setTheme(theme: ThemeMode)
    suspend fun setDefaultSize(sizeDp: Int)
    suspend fun setDefaultErrorCorrection(ec: ErrorCorrection)
    suspend fun setLanguage(tag: String)
    suspend fun setHaptics(enabled: Boolean)
}
