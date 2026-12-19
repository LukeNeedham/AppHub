package com.lukeneedham.apphub.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

internal val LightAppThemeValues = AppThemeValues(
    colors = AppThemeValues.Colors(
        background = Color(0xFFFAF7F3),
        card = Color.White,
        border = Color(0xFFEAE3DA),
        textPrimary = Color(0xFF211C17),
        textSecondary = Color(0xFF756A5F),
        accent = Color(0xFF9A6334),
        onAccent = Color.White,
        action = Color(0xFF5B4BDB),
        building = Color(0xFF3F8CF0),
        installed = Color(0xFF2FA36B),
        stale = Color(0xFFE29A1B),
        failed = Color(0xFFD93F57),
        idle = Color(0xFF756A5F),
    ),
    typefaces = AppThemeValues.Typefaces(body = FontFamily.Default),
)
