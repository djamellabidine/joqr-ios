// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joqr.app.BuildConfig
import com.joqr.app.R
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.repository.ThemeMode
import com.joqr.app.ui.components.SectionTitle

private data class AppearanceOption(
    val mode: ThemeMode,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private data class LanguageOption(
    val tag: String,
    val nativeName: String,
    val subtitle: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val systemLabel = stringResource(R.string.system_label)

    val appearanceOptions = listOf(
        AppearanceOption(ThemeMode.SYSTEM, systemLabel, "Follows system light or dark theme", Icons.Rounded.BrightnessAuto),
        AppearanceOption(ThemeMode.LIGHT, "Light", "Clean bright surfaces with high contrast", Icons.Rounded.LightMode),
        AppearanceOption(ThemeMode.DARK, "Dark", "Low-glare slate surfaces for night comfort", Icons.Rounded.DarkMode),
        AppearanceOption(ThemeMode.AMOLED, "AMOLED", "True pitch-black surfaces for OLED displays", Icons.Rounded.Contrast)
    )

    val languageOptions = listOf(
        LanguageOption("system", systemLabel, "Matches your device language", Icons.Rounded.Language),
        LanguageOption("en", "English", "English (LTR)", Icons.Rounded.Translate),
        LanguageOption("ar", "العربية", "Arabic · RTL layout", Icons.Rounded.Translate),
        LanguageOption("es", "Español", "Spanish", Icons.Rounded.Translate),
        LanguageOption("fr", "Français", "French", Icons.Rounded.Translate),
        LanguageOption("de", "Deutsch", "German", Icons.Rounded.Translate)
    )

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_settings)) }) }) { padding ->
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTitle(stringResource(R.string.appearance))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    appearanceOptions.forEachIndexed { index, option ->
                        val selected = settings.theme == option.mode
                        SelectableOptionRow(
                            icon = option.icon,
                            title = option.title,
                            subtitle = option.subtitle,
                            selected = selected,
                            onClick = { viewModel.setTheme(option.mode) }
                        )
                        if (index < appearanceOptions.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            )
                        }
                    }
                }
            }
            Text("Dynamic Material You colors are used automatically on Android 12+.", style = MaterialTheme.typography.bodySmall)

            SectionTitle(stringResource(R.string.language))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    languageOptions.forEachIndexed { index, lang ->
                        val selected = settings.language == lang.tag
                        SelectableOptionRow(
                            icon = lang.icon,
                            title = lang.nativeName,
                            subtitle = lang.subtitle,
                            selected = selected,
                            onClick = { viewModel.setLanguage(lang.tag) }
                        )
                        if (index < languageOptions.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            )
                        }
                    }
                }
            }

            SectionTitle(stringResource(R.string.defaults))
            Column {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ErrorCorrection.entries.forEach { ec ->
                        FilterChip(
                            selected = settings.defaultErrorCorrection == ec,
                            onClick = { viewModel.setErrorCorrection(ec) },
                            label = { Text(ec.label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Default QR size: ${settings.defaultSizeDp} dp", style = MaterialTheme.typography.bodyLarge)
                Slider(
                    value = settings.defaultSizeDp.toFloat(),
                    onValueChange = { viewModel.setSize(it.toInt()) },
                    valueRange = 200f..420f
                )
            }
            SectionTitle(stringResource(R.string.behavior))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text(stringResource(R.string.haptics), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = settings.hapticsEnabled, onCheckedChange = viewModel::setHaptics)
            }

            SectionTitle(stringResource(R.string.about_title))
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Image(
                            painter = painterResource(R.drawable.ic_joqr_mark),
                            contentDescription = "JoQR logo",
                            modifier = Modifier.size(56.dp)
                        )
                        Column {
                            Text(
                                "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                stringResource(R.string.created_by),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(stringResource(R.string.about_desc), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.copyright_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SelectableOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (selected) "Selected" else "Not selected",
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    }
}
