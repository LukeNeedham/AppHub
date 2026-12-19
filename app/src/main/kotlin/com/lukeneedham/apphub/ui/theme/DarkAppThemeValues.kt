package com.lukeneedham.apphub.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

internal val DarkAppThemeValues = AppThemeValues(
    colors = AppThemeValues.Colors(
        background = Color(0xFF16120E),
        card = Color(0xFF1D1914),
        border = Color(0xFF373028),
        textPrimary = Color(0xFFEDE6DF),
        textSecondary = Color(0xFFB3A89C),
        accent = Color(0xFFE0B88C),
        onAccent = Color(0xFF3E2308),
        action = Color(0xFFB9B0FF),
        building = Color(0xFF3F8CF0),
        installed = Color(0xFF2FA36B),
        stale = Color(0xFFE29A1B),
        failed = Color(0xFFFF8A9B),
        idle = Color(0xFFB3A89C),
    ),
    typefaces = AppThemeValues.Typefaces(body = FontFamily.Default),
)
