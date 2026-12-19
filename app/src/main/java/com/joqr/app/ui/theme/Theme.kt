// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.joqr.app.domain.repository.ThemeMode

val LightColors = lightColorScheme(
    primary = PrimaryLight, onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight, onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight, secondaryContainer = SecondaryContainerLight,
    tertiary = TertiaryLight, tertiaryContainer = TertiaryContainerLight,
    surface = SurfaceLight, surfaceVariant = SurfaceVariantLight,
    background = SurfaceLight, outline = OutlineLight
)

val DarkColors = darkColorScheme(
    primary = PrimaryDark, onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark, onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark, secondaryContainer = SecondaryContainerDark,
    tertiary = TertiaryDark, tertiaryContainer = TertiaryContainerDark,
    surface = SurfaceDark, surfaceVariant = SurfaceVariantDark,
    background = SurfaceDark, outline = OutlineDark
)

val AmoledColors = darkColorScheme(
    primary = PrimaryDark, onPrimary = OnPrimaryDark,
    primaryContainer = Color(0xFF141B36), onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark, secondaryContainer = Color(0xFF161E33),
    tertiary = TertiaryDark, tertiaryContainer = Color(0xFF241B3F),
    surface = Color(0xFF000000), surfaceVariant = Color(0xFF10131C),
    background = Color(0xFF000000), outline = Color(0xFF6B7285)
)

@Composable
fun JoQRTheme(themeMode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when (themeMode) {
        ThemeMode.SYSTEM -> when {
            dynamicAvailable && systemDark -> dynamicDarkColorScheme(context)
            dynamicAvailable -> dynamicLightColorScheme(context)
            systemDark -> DarkColors
            else -> LightColors
        }
        ThemeMode.LIGHT -> if (dynamicAvailable) dynamicLightColorScheme(context) else LightColors
        ThemeMode.DARK -> if (dynamicAvailable) dynamicDarkColorScheme(context) else DarkColors
        ThemeMode.AMOLED -> AmoledColors
    }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}
