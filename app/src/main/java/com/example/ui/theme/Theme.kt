package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.util.AppThemeMode

private fun buildDarkScheme(accent: ThemeAccent, bgStyle: ThemeBackgroundStyle) = darkColorScheme(
    primary = accent.primaryDark,
    onPrimary = Color(0xFF062018),
    primaryContainer = accent.containerDark,
    onPrimaryContainer = accent.onContainerDark,
    secondary = NavyDarkSecondary,
    onSecondary = NavyDarkOnSecondary,
    secondaryContainer = NavyDarkSecondaryContainer,
    onSecondaryContainer = NavyDarkOnSecondaryContainer,
    tertiary = AmberDarkTertiary,
    onTertiary = Color(0xFF1F1200),
    tertiaryContainer = AmberDarkTertiaryContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = when (bgStyle) {
        ThemeBackgroundStyle.SOFT_TINT -> Color(0xFF0B1420)
        ThemeBackgroundStyle.AURORA_MIST -> Color(0xFF0A1624)
        ThemeBackgroundStyle.SLATE_GRID -> Color(0xFF0F172A)
        ThemeBackgroundStyle.CLEAN -> CharcoalBackground
    },
    onBackground = TextPrimaryDark,
    surface = CharcoalSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF080D19),
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceVariant,
    surfaceContainerHigh = CharcoalSurfaceHighest,
    surfaceContainerHighest = Color(0xFF334155),
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

private fun buildLightScheme(accent: ThemeAccent, bgStyle: ThemeBackgroundStyle) = lightColorScheme(
    primary = accent.primaryLight,
    onPrimary = Color.White,
    primaryContainer = accent.containerLight,
    onPrimaryContainer = accent.onContainerLight,
    secondary = DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = DeepNavyContainer,
    onSecondaryContainer = DeepNavy,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = Color(0xFF451A03),
    background = when (bgStyle) {
        ThemeBackgroundStyle.SOFT_TINT -> accent.containerLight.copy(alpha = 0.25f).let {
            Color(
                red = 0.96f * (1f - it.alpha) + accent.brightLight.red * it.alpha,
                green = 0.97f * (1f - it.alpha) + accent.brightLight.green * it.alpha,
                blue = 0.98f * (1f - it.alpha) + accent.brightLight.blue * it.alpha,
                alpha = 1f
            )
        }
        ThemeBackgroundStyle.AURORA_MIST -> Color(0xFFF0F9FF)
        ThemeBackgroundStyle.SLATE_GRID -> Color(0xFFF1F5F9)
        ThemeBackgroundStyle.CLEAN -> SoftWhite
    },
    onBackground = TextPrimaryLight,
    surface = SurfaceWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceSubtleLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ExpenseRed,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private fun buildDynamicShapes(roundnessDp: Float): Shapes {
    val r = roundnessDp.coerceIn(10f, 32f)
    return Shapes(
        extraSmall = RoundedCornerShape((r * 0.35f).dp),
        small = RoundedCornerShape((r * 0.55f).dp),
        medium = RoundedCornerShape((r * 0.72f).dp),
        large = RoundedCornerShape((r * 0.9f).dp),
        extraLarge = RoundedCornerShape(r.dp)
    )
}

private fun Typography.scaled(scale: Float): Typography {
    if (scale in 0.98f..1.02f) return this
    val s = scale.coerceIn(0.9f, 1.18f)
    return Typography(
        displayLarge = displayLarge.copy(fontSize = displayLarge.fontSize * s),
        displayMedium = displayMedium.copy(fontSize = displayMedium.fontSize * s),
        displaySmall = displaySmall.copy(fontSize = displaySmall.fontSize * s),
        headlineLarge = headlineLarge.copy(fontSize = headlineLarge.fontSize * s),
        headlineMedium = headlineMedium.copy(fontSize = headlineMedium.fontSize * s),
        headlineSmall = headlineSmall.copy(fontSize = headlineSmall.fontSize * s),
        titleLarge = titleLarge.copy(fontSize = titleLarge.fontSize * s),
        titleMedium = titleMedium.copy(fontSize = titleMedium.fontSize * s),
        titleSmall = titleSmall.copy(fontSize = titleSmall.fontSize * s),
        bodyLarge = bodyLarge.copy(fontSize = bodyLarge.fontSize * s),
        bodyMedium = bodyMedium.copy(fontSize = bodyMedium.fontSize * s),
        bodySmall = bodySmall.copy(fontSize = bodySmall.fontSize * s),
        labelLarge = labelLarge.copy(fontSize = labelLarge.fontSize * s),
        labelMedium = labelMedium.copy(fontSize = labelMedium.fontSize * s),
        labelSmall = labelSmall.copy(fontSize = labelSmall.fontSize * s)
    )
}

val FinanceManagerShapes = buildDynamicShapes(22f)

@Composable
fun FinanceManagerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkTheme: Boolean = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    },
    isBengali: Boolean = false,
    dynamicColor: Boolean = false,
    resolvedTheme: ResolvedTheme = ResolvedTheme(
        config = ThemeConfig(appMode = themeMode),
        effectiveCardStyle = CardMaterialStyle.GRADIENT,
        isLockedByAdmin = false,
        allowedStyles = CardMaterialStyle.entries.toSet(),
        featuredTheme = CardMaterialStyle.WATER_GLASS,
        isPreviewActive = false
    ),
    content: @Composable () -> Unit
) {
    val accent = resolvedTheme.config.accent
    val bgStyle = resolvedTheme.config.backgroundStyle
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkScheme(accent, bgStyle)
        else -> buildLightScheme(accent, bgStyle)
    }

    CompositionLocalProvider(LocalDynamicTheme provides resolvedTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isBengali).scaled(resolvedTheme.config.fontScale),
            shapes = buildDynamicShapes(resolvedTheme.config.roundnessDp),
            content = content
        )
    }
}
