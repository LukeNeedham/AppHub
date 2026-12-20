package com.lukeneedham.apphub.ui.theme

import androidx.compose.ui.graphics.Color

internal val DarkColors = AppThemeValues.Colors(
    background = Color(0xFF16120E),
    card = Color(0xFF1D1914),
    border = Color(0xFF373028),
    text = AppThemeValues.Colors.Text(
        primary = Color(0xFFEDE6DF),
        secondary = Color(0xFFB3A89C),
    ),
    accent = AppThemeValues.Colors.Accent(
        background = Color(0xFFE0B88C),
        text = Color(0xFF3E2308),
    ),
    action = Color(0xFFB9B0FF),
    status = AppThemeValues.Colors.Status(
        building = Color(0xFF3F8CF0),
        installed = Color(0xFF2FA36B),
        stale = Color(0xFFE29A1B),
        failed = Color(0xFFFF8A9B),
        idle = Color(0xFFB3A89C),
    ),
)
