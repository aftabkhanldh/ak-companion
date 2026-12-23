package com.aftabkhan.akcompanion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme

@Immutable
data class AkPalette(
    val voidBg: Color = Color(0xFF000000),
    val surface: Color = Color(0xFF0C1420),
    val elevatedSurface: Color = Color(0xFF101B2B),
    val accent: Color = Color(0xFF5FE1FF),
    val accentSecondary: Color = Color(0xFF8B7CFF),
    val warning: Color = Color(0xFFFFB547),
    val danger: Color = Color(0xFFE06C75),
    val textPrimary: Color = Color(0xFFEAF6FF),
    val textSecondary: Color = Color(0xBFEAF6FF), // 75% crisp legible alpha
    val border: Color = Color(0x335FE1FF) // Primary accent at 20% alpha
)

fun paletteFor(theme: EnvironmentTheme): AkPalette = when (theme) {
    EnvironmentTheme.VOID_CYAN -> AkPalette(
        voidBg = Color(0xFF000000),
        surface = Color(0xFF0C1420),
        elevatedSurface = Color(0xFF111D2D),
        accent = Color(0xFF5FE1FF),
        accentSecondary = Color(0xFF8B7CFF),
        border = Color(0xFF5FE1FF).copy(alpha = 0.20f)
    )
    EnvironmentTheme.OBSIDIAN_NOIR -> AkPalette(
        voidBg = Color(0xFF000000),
        surface = Color(0xFF0E1117),
        elevatedSurface = Color(0xFF151923),
        accent = Color(0xFFC8A872),
        accentSecondary = Color(0xFF8FAFC9),
        border = Color(0xFFC8A872).copy(alpha = 0.20f)
    )
    EnvironmentTheme.CIPHER_GRID -> AkPalette(
        voidBg = Color(0xFF000404),
        surface = Color(0xFF081617),
        elevatedSurface = Color(0xFF0D2122),
        accent = Color(0xFF39E8CC),
        accentSecondary = Color(0xFF2B8D9E),
        border = Color(0xFF39E8CC).copy(alpha = 0.20f)
    )
    EnvironmentTheme.ECLIPSE_GOLD -> AkPalette(
        voidBg = Color(0xFF020201),
        surface = Color(0xFF12100C),
        elevatedSurface = Color(0xFF1A1711),
        accent = Color(0xFFDAB56B),
        accentSecondary = Color(0xFF9C8454),
        border = Color(0xFFDAB56B).copy(alpha = 0.20f)
    )
    EnvironmentTheme.TWILIGHT_SLATE -> AkPalette(
        voidBg = Color(0xFF020105),
        surface = Color(0xFF100E1B),
        elevatedSurface = Color(0xFF171428),
        accent = Color(0xFF9F92FF),
        accentSecondary = Color(0xFF5D78C9),
        border = Color(0xFF9F92FF).copy(alpha = 0.20f)
    )
    EnvironmentTheme.CRIMSON_STEALTH -> AkPalette(
        voidBg = Color(0xFF030102),
        surface = Color(0xFF150C0F),
        elevatedSurface = Color(0xFF1E1115),
        accent = Color(0xFFD9646A),
        accentSecondary = Color(0xFF927278),
        border = Color(0xFFD9646A).copy(alpha = 0.20f)
    )
    EnvironmentTheme.TITANIUM -> AkPalette(
        voidBg = Color(0xFF000102),
        surface = Color(0xFF10141B),
        elevatedSurface = Color(0xFF171D26),
        accent = Color(0xFFC2D2E2),
        accentSecondary = Color(0xFF70829A),
        border = Color(0xFFC2D2E2).copy(alpha = 0.20f)
    )
    EnvironmentTheme.AMBER_DUSK -> AkPalette(
        voidBg = Color(0xFF030200),
        surface = Color(0xFF15100A),
        elevatedSurface = Color(0xFF1F170E),
        accent = Color(0xFFFFB547),
        accentSecondary = Color(0xFFB87F48),
        border = Color(0xFFFFB547).copy(alpha = 0.20f)
    )
}

@OptIn(ExperimentalTextApi::class)
val OxaniumFont = FontFamily(
    Font(
        resId = R.font.oxanium_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.oxanium_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.oxanium_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.oxanium_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val Exo2Font = FontFamily(
    Font(
        resId = R.font.exo2_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.exo2_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.exo2_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

private val LocalAkPalette = staticCompositionLocalOf { paletteFor(EnvironmentTheme.VOID_CYAN) }

@Composable
fun akPalette(): AkPalette = LocalAkPalette.current

private val AkTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        letterSpacing = 0.4.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = 0.3.sp
    ),
    titleMedium = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = 0.2.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Exo2Font,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Exo2Font,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    labelLarge = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = 0.9.sp
    ),
    labelMedium = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.0.sp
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
        tertiary = palette.warning,
        background = palette.voidBg,
        surface = palette.surface,
        surfaceVariant = palette.elevatedSurface,
        onPrimary = palette.voidBg,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = palette.danger
    )

    CompositionLocalProvider(LocalAkPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AkTypography,
            content = content
        )
    }
}
