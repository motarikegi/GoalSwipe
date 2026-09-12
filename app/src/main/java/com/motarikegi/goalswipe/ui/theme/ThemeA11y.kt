@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.motarikegi.goalswipe.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.ui.unit.dp

enum class ThemeMode { System, Light, Dark }

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.System,
    val highContrast: Boolean = false
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF224488),
    onPrimary = Color.White,
    secondary = Color(0xFF006D77),
    onSecondary = Color.White,
    tertiary = Color(0xFF7B2CBF),
    onTertiary = Color.White,
    background = Color(0xFFFDFDFE),
    onBackground = Color(0xFF111315),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111315),
    error = Color(0xFFB00020),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF92B4FF),
    onPrimary = Color(0xFF0A1730),
    secondary = Color(0xFF79D2D8),
    onSecondary = Color(0xFF002022),
    tertiary = Color(0xFFD0A6FF),
    onTertiary = Color(0xFF23043A),
    background = Color(0xFF101214),
    onBackground = Color(0xFFE9EAEC),
    surface = Color(0xFF15171A),
    onSurface = Color(0xFFE9EAEC),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

// High contrast variants (WCAG目標コントラスト比の確保/明暗強調)
private fun highContrast(cs: ColorScheme, dark: Boolean): ColorScheme = cs.copy(
    primary = if (dark) Color(0xFFB3CCFF) else Color(0xFF0B2E73),
    onPrimary = if (dark) Color(0xFF001433) else Color.White,
    secondary = if (dark) Color(0xFFA7EFF3) else Color(0xFF094145),
    onSecondary = if (dark) Color(0xFF001F21) else Color.White,
    background = if (dark) Color(0xFF0B0D0F) else Color(0xFFFFFFFF),
    onBackground = if (dark) Color(0xFFF5F6F7) else Color(0xFF0A0B0C),
    surface = if (dark) Color(0xFF0F1113) else Color(0xFFFFFFFF),
    onSurface = if (dark) Color(0xFFF5F6F7) else Color(0xFF0A0B0C),
    error = if (dark) Color(0xFFFFDAD6) else Color(0xFF8C0009),
    onError = if (dark) Color(0xFF410002) else Color.White,
)

private val AppTypography = Typography() // sp を使用（端末のダイナミックタイプに追従）
private val AppShapes = Shapes()

@Composable
fun AppTheme(settings: ThemeSettings = ThemeSettings(), content: @Composable () -> Unit) {
    val dark = when (settings.mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    var scheme: ColorScheme = if (dark) DarkColors else LightColors
    if (settings.highContrast) scheme = highContrast(scheme, dark)

    // 最小タッチターゲット48dpを強制
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 48.dp) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}
