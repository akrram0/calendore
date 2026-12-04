package com.cal.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Immutable
data class CalColorPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val accentLime: Color,
    val onAccentLime: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color
)

@Immutable
data class CalendarTone(
    val base: Color,
    val tint: Color,
    val onTint: Color,
    val onBase: Color
)

object CalSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
    val xxxl = 64.dp
    val dockBottomClearance = 96.dp
}

object CalRadius {
    val sm = 12.dp
    val fab = 16.dp
    val md = 20.dp
    val lg = 28.dp
    val full = 999.dp
}

val LightCalColors = CalColorPalette(
    isDark = false,
    background = Color(0xFFF7F7FA),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEFEFF5),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0xFFE6E6EE),
    textPrimary = Color(0xFF18181B),
    textSecondary = Color(0xFF6B6B76),
    primary = Color(0xFF4736D1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAE7FB),
    onPrimaryContainer = Color(0xFF2B1FA3),
    accentLime = Color(0xFFCEEE3A),
    onAccentLime = Color(0xFF18181B),
    danger = Color(0xFFD94632),
    dangerContainer = Color(0xFFFDE6E1),
    onDangerContainer = Color(0xFF8C2314)
)

val DarkCalColors = CalColorPalette(
    isDark = true,
    background = Color(0xFF0E0E13),
    surface = Color(0xFF181822),
    surfaceMuted = Color(0xFF222230),
    surfaceElevated = Color(0xFF1F1F2C),
    border = Color(0xFF2C2C3C),
    textPrimary = Color(0xFFF4F4F6),
    textSecondary = Color(0xFFA1A1AA),
    primary = Color(0xFF6D5DF6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF28234A),
    onPrimaryContainer = Color(0xFFD6D0FF),
    accentLime = Color(0xFFCEEE3A),
    onAccentLime = Color(0xFF18181B),
    danger = Color(0xFFEF624E),
    dangerContainer = Color(0xFF3B1B18),
    onDangerContainer = Color(0xFFFFD6D0)
)

val PresetCalendarHexes = listOf(
    "#4736D1",
    "#E04F33",
    "#5E8B00",
    "#D92D7A",
    "#2F80ED"
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF4736D1)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

fun calendarToneFor(hex: String, isDark: Boolean): CalendarTone {
    val normalized = hex.uppercase()
    if (!isDark) {
        when (normalized) {
            "#4736D1" -> return CalendarTone(Color(0xFF4736D1), Color(0xFFEAE7FB), Color(0xFF2B1FA3), Color(0xFFFFFFFF))
            "#E04F33" -> return CalendarTone(Color(0xFFE04F33), Color(0xFFFCE0D7), Color(0xFF8F2714), Color(0xFFFFFFFF))
            "#5E8B00" -> return CalendarTone(Color(0xFF5E8B00), Color(0xFFE5F2C9), Color(0xFF385400), Color(0xFFFFFFFF))
            "#D92D7A" -> return CalendarTone(Color(0xFFD92D7A), Color(0xFFFCE0EE), Color(0xFF8D134B), Color(0xFFFFFFFF))
            "#2F80ED" -> return CalendarTone(Color(0xFF2F80ED), Color(0xFFDCEBFB), Color(0xFF134A94), Color(0xFFFFFFFF))
        }
    } else {
        when (normalized) {
            "#4736D1" -> return CalendarTone(Color(0xFF5A4AE3), Color(0xFF26214A), Color(0xFFD9D4FF), Color(0xFFFFFFFF))
            "#E04F33" -> return CalendarTone(Color(0xFFE04F33), Color(0xFF3E201A), Color(0xFFFFD3C8), Color(0xFFFFFFFF))
            "#5E8B00" -> return CalendarTone(Color(0xFF5E8B00), Color(0xFF253314), Color(0xFFD5EDA2), Color(0xFFFFFFFF))
            "#D92D7A" -> return CalendarTone(Color(0xFFD92D7A), Color(0xFF3E1A2B), Color(0xFFFFCFE4), Color(0xFFFFFFFF))
            "#2F80ED" -> return CalendarTone(Color(0xFF2F80ED), Color(0xFF192B45), Color(0xFFC6DFFF), Color(0xFFFFFFFF))
        }
    }

    val base = parseHexColor(hex)
    val tint = if (isDark) lerp(base, Color(0xFF181822), 0.78f) else lerp(base, Color.White, 0.84f)
    val onTint = if (isDark) lerp(base, Color.White, 0.72f) else lerp(base, Color(0xFF18181B), 0.45f)
    val onBase = if (base.luminance() > 0.55f) Color(0xFF18181B) else Color.White
    return CalendarTone(base = base, tint = tint, onTint = onTint, onBase = onBase)
}
