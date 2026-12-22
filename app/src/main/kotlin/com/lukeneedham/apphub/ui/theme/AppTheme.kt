package com.lukeneedham.apphub.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The scheme Material components (buttons, text fields, sheets, ripples) read; the app's own code reads [AppThemeValues.Colors]. */
private fun AppThemeValues.Colors.toMaterial(dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = accent.background,
    onPrimary = accent.text,
    background = background,
    onBackground = text.primary,
    surface = background,
    onSurface = text.primary,
    onSurfaceVariant = text.secondary,
    surfaceContainerLowest = card,
    surfaceContainerLow = card,
    surfaceContainer = card,
    surfaceContainerHigh = card,
    surfaceContainerHighest = card,
    outline = border,
    outlineVariant = border,
    error = status.failed,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val base = Typography()
private val AppTypography = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

object AppTheme {
    val current: AppThemeValues
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTheme.current
}

@Composable
fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // Only the colours differ between light and dark: the typefaces are built once, here
    val values = AppThemeValues(
        colors = if (darkTheme) DarkColors else LightColors,
        typefaces = AppThemeValues.Typefaces(body = FontFamily.Default),
    )
    CompositionLocalProvider(LocalAppTheme provides values) {
        // The one place Material is set up: its components (buttons, sheets, ripples) read this scheme and these shapes and styles. The app's own code never reads them.
        @Suppress("NoMaterialTheme")
        androidx.compose.material3.MaterialTheme( // lint:ignore no-material-theme: the one place that sets Material up for its own components
            colorScheme = values.colors.toMaterial(darkTheme),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
