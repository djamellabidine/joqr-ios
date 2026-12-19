// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.repository.AppSettings
import com.joqr.app.domain.repository.SettingsRepository
import com.joqr.app.domain.repository.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    fun setTheme(theme: ThemeMode) = viewModelScope.launch { repository.setTheme(theme) }
    fun setSize(size: Int) = viewModelScope.launch { repository.setDefaultSize(size.coerceIn(200, 420)) }
    fun setErrorCorrection(ec: ErrorCorrection) = viewModelScope.launch { repository.setDefaultErrorCorrection(ec) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { repository.setHaptics(enabled) }
    fun setLanguage(tag: String) = viewModelScope.launch {
        repository.setLanguage(tag)
        AppCompatDelegate.setApplicationLocales(
            if (tag == "system") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        )
    }
}
