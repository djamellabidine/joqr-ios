// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.repository.AppSettings
import com.joqr.app.domain.repository.SettingsRepository
import com.joqr.app.domain.repository.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "joqr_settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(@ApplicationContext private val context: Context) : SettingsRepository {
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val SIZE = intPreferencesKey("default_size")
        val EC = stringPreferencesKey("default_ec")
        val LANGUAGE = stringPreferencesKey("language")
        val HAPTICS = booleanPreferencesKey("haptics")
    }

    override val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p ->
        AppSettings(
            theme = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM),
            defaultSizeDp = p[Keys.SIZE] ?: 280,
            defaultErrorCorrection = runCatching { ErrorCorrection.valueOf(p[Keys.EC] ?: ErrorCorrection.M.name) }.getOrDefault(ErrorCorrection.M),
            language = p[Keys.LANGUAGE] ?: "system",
            hapticsEnabled = p[Keys.HAPTICS] ?: true
        )
    }

    override suspend fun setTheme(theme: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME] = theme.name }
    }

    override suspend fun setDefaultSize(sizeDp: Int) {
        context.settingsDataStore.edit { it[Keys.SIZE] = sizeDp }
    }

    override suspend fun setDefaultErrorCorrection(ec: ErrorCorrection) {
        context.settingsDataStore.edit { it[Keys.EC] = ec.name }
    }

    override suspend fun setLanguage(tag: String) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = tag }
    }

    override suspend fun setHaptics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }
}
