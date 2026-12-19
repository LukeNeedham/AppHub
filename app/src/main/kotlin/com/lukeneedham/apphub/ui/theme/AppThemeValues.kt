package com.lukeneedham.apphub.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What the theme holds, in groups: the [colors] and the [typefaces]. The theme has no text styles or shapes (`docs/app-conventions.md` in
 * ci-workflows, *Theme*). Read with `AppTheme.current`; [AppTheme] hands Material components their own scheme built from the colours.
 */
@Immutable
data class AppThemeValues(
    val colors: AppColors,
    val typefaces: AppTypefaces,
)

internal val LightAppThemeValues = AppThemeValues(colors = LightAppColors, typefaces = DefaultAppTypefaces)

internal val DarkAppThemeValues = AppThemeValues(colors = DarkAppColors, typefaces = DefaultAppTypefaces)

internal val LocalAppTheme = staticCompositionLocalOf { LightAppThemeValues }
