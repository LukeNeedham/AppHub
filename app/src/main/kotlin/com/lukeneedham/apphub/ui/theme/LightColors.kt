package com.lukeneedham.apphub.ui.theme

import androidx.compose.ui.graphics.Color

internal val LightColors = AppThemeValues.Colors(
    background = Color(0xFFFAF7F3),
    card = Color.White,
    border = Color(0xFFEAE3DA),
    text = AppThemeValues.Colors.Text(
        primary = Color(0xFF211C17),
        secondary = Color(0xFF756A5F),
    ),
    accent = AppThemeValues.Colors.Accent(
        background = Color(0xFF9A6334),
        text = Color.White,
    ),
    action = Color(0xFF5B4BDB),
    status = AppThemeValues.Colors.Status(
        building = Color(0xFF3F8CF0),
        installed = Color(0xFF2FA36B),
        stale = Color(0xFFE29A1B),
        failed = Color(0xFFD93F57),
        idle = Color(0xFF756A5F),
    ),
)
