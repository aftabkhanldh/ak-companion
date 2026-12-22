package com.aftabkhan.akcompanion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme

@Immutable
data class AkPalette(
    val voidBg: Color,
    val baseBg: Color,
    val elevatedBg: Color,
    val glassSurface: Color,
    val hairline: Color,
    val accent: Color,
    val accentSecondary: Color,
    val textPrimary: Color = Color(0xFFEEF2F7),
    val textSecondary: Color = Color(0xFF98A6B7),
    val textMuted: Color = Color(0xFF5D6A7A),
    val ok: Color = Color(0xFF78B79F),
    val danger: Color = Color(0xFFC96A6A)
)

fun paletteFor(theme: EnvironmentTheme): AkPalette = when (theme) {
    EnvironmentTheme.DARK_HOLLYWOOD -> AkPalette(
        voidBg = Color(0xFF040507),
        baseBg = Color(0xFF080B10),
        elevatedBg = Color(0xFF0D1118),
        glassSurface = Color(0x990A0D12),
        hairline = Color(0x18D6E2F0),
        accent = Color(0xFFC49E63),
        accentSecondary = Color(0xFF8FB2D1)
    )
    EnvironmentTheme.MATRIX_HOLOGRAM -> AkPalette(
        voidBg = Color(0xFF020505),
        baseBg = Color(0xFF040E0D),
        elevatedBg = Color(0xFF071614),
        glassSurface = Color(0x99050D0D),
        hairline = Color(0x1A68E8D4),
        accent = Color(0xFF38E1C8),
        accentSecondary = Color(0xFF1CA68E)
    )
    EnvironmentTheme.OBSIDIAN_GOLD -> AkPalette(
        voidBg = Color(0xFF050403),
        baseBg = Color(0xFF0B0906),
        elevatedBg = Color(0xFF120F0A),
        glassSurface = Color(0x990C0A07),
        hairline = Color(0x1AD4AF6E),
        accent = Color(0xFFD4AF6E),
        accentSecondary = Color(0xFF8F7446)
    )
    EnvironmentTheme.CYBER_CYAN -> AkPalette(
        voidBg = Color(0xFF020509),
        baseBg = Color(0xFF060C14),
        elevatedBg = Color(0xFF0A1420),
        glassSurface = Color(0x99060C13),
        hairline = Color(0x1A67D3F2),
        accent = Color(0xFF67D3F2),
        accentSecondary = Color(0xFF3B7EA1)
    )
    EnvironmentTheme.TWILIGHT_VIOLET -> AkPalette(
        voidBg = Color(0xFF040307),
        baseBg = Color(0xFF0A0712),
        elevatedBg = Color(0xFF110D1C),
        glassSurface = Color(0x99090710),
        hairline = Color(0x1AA792D9),
        accent = Color(0xFFA792D9),
        accentSecondary = Color(0xFF6C619C)
    )
    EnvironmentTheme.CRIMSON_NOIR -> AkPalette(
        voidBg = Color(0xFF050304),
        baseBg = Color(0xFF100708),
        elevatedBg = Color(0xFF180C0E),
        glassSurface = Color(0x990D0608),
        hairline = Color(0x1AC95858),
        accent = Color(0xFFC95858),
        accentSecondary = Color(0xFF8C6A6A)
    )
    EnvironmentTheme.ASTRAL_STEEL -> AkPalette(
        voidBg = Color(0xFF040508),
        baseBg = Color(0xFF0B0E14),
        elevatedBg = Color(0xFF121720),
        glassSurface = Color(0x99090C11),
        hairline = Color(0x1AB8C8DC),
        accent = Color(0xFFB8C8DC),
        accentSecondary = Color(0xFF6D7F96)
    )
    EnvironmentTheme.SOLAR_AMBER -> AkPalette(
        voidBg = Color(0xFF050402),
        baseBg = Color(0xFF100A05),
        elevatedBg = Color(0xFF171009),
        glassSurface = Color(0x990D0905),
        hairline = Color(0x1AD99B52),
        accent = Color(0xFFD99B52),
        accentSecondary = Color(0xFF9C6F3E)
    )
}

private val LocalAkPalette = staticCompositionLocalOf { paletteFor(EnvironmentTheme.DARK_HOLLYWOOD) }

@Composable
fun akPalette(): AkPalette = LocalAkPalette.current

private val AkTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.6.sp
    )
)

@Composable
fun AkTheme(
    theme: EnvironmentTheme,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(theme)
    val scheme = darkColorScheme(
        primary = palette.accent,
        secondary = palette.accentSecondary,
        background = palette.voidBg,
        surface = palette.elevatedBg,
        onPrimary = palette.voidBg,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary
    )

    CompositionLocalProvider(LocalAkPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AkTypography,
            content = content
        )
    }
}
