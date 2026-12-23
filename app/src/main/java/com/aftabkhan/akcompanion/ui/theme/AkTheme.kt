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
    val voidBg: Color = Color(0xFF05070A),
    val splashBg: Color = Color(0xFF030507),
    val ambientBg: Color = Color(0xFF0B0F17),
    val surface: Color = Color(0xFF11161F),
    val chipFill: Color = Color(0xFF18202C),
    val border: Color = Color(0xFF2E3B50),
    val dockSurface: Color = Color(0xFF0A0D14),
    val dockHairline: Color = Color(0xFF263143),
    val accent: Color = Color(0xFFE2B46E),
    val accentSecondary: Color = Color(0xFF63D2FF),
    val warning: Color = Color(0xFFF5A623),
    val danger: Color = Color(0xFFE06C75),
    val textPrimary: Color = Color(0xFFF3F7FC),
    val textSecondary: Color = Color(0xFF9FB0C7),
    val topHighlight: Color = Color(0x0FFFFFFF) // #FFFFFF @ 6% alpha
)

fun paletteFor(theme: EnvironmentTheme): AkPalette = when (theme) {
    EnvironmentTheme.CHRONO_GOLD -> AkPalette()
    EnvironmentTheme.OBSIDIAN_NOIR -> AkPalette(
        accent = Color(0xFFCBB082),
        accentSecondary = Color(0xFF8FB2D1),
        border = Color(0xFF333C4A)
    )
    EnvironmentTheme.CIPHER_GRID -> AkPalette(
        voidBg = Color(0xFF030707),
        ambientBg = Color(0xFF071314),
        surface = Color(0xFF0D1B1C),
        chipFill = Color(0xFF142628),
        border = Color(0xFF234547),
        accent = Color(0xFF39E8CC),
        accentSecondary = Color(0xFF63D2FF),
        dockSurface = Color(0xFF060E0F),
        dockHairline = Color(0xFF1D383A)
    )
    EnvironmentTheme.VOID_CYAN -> AkPalette(
        voidBg = Color(0xFF000000),
        ambientBg = Color(0xFF070C14),
        surface = Color(0xFF0C1420),
        chipFill = Color(0xFF152030),
        border = Color(0xFF25374F),
        accent = Color(0xFF5FE1FF),
        accentSecondary = Color(0xFF8B7CFF),
        dockSurface = Color(0xFF060A11),
        dockHairline = Color(0xFF1D2C42)
    )
    EnvironmentTheme.TWILIGHT_SLATE -> AkPalette(
        ambientBg = Color(0xFF0D0B18),
        surface = Color(0xFF141122),
        chipFill = Color(0xFF1E1A30),
        border = Color(0xFF352F52),
        accent = Color(0xFFA79BFF),
        accentSecondary = Color(0xFF63D2FF)
    )
    EnvironmentTheme.CRIMSON_STEALTH -> AkPalette(
        ambientBg = Color(0xFF12090C),
        surface = Color(0xFF191014),
        chipFill = Color(0xFF24171D),
        border = Color(0xFF452C34),
        accent = Color(0xFFD9646A),
        accentSecondary = Color(0xFFE2B46E)
    )
    EnvironmentTheme.TITANIUM -> AkPalette(
        ambientBg = Color(0xFF0E1219),
        surface = Color(0xFF141922),
        chipFill = Color(0xFF1D2532),
        border = Color(0xFF344154),
        accent = Color(0xFFC8D6E8),
        accentSecondary = Color(0xFF63D2FF)
    )
    EnvironmentTheme.AMBER_DUSK -> AkPalette(
        ambientBg = Color(0xFF120D08),
        surface = Color(0xFF1A140D),
        chipFill = Color(0xFF261D14),
        border = Color(0xFF473726),
        accent = Color(0xFFFFB547),
        accentSecondary = Color(0xFFE2B46E)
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

private val LocalAkPalette = staticCompositionLocalOf { paletteFor(EnvironmentTheme.CHRONO_GOLD) }

@Composable
fun akPalette(): AkPalette = LocalAkPalette.current

private val AkTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        letterSpacing = 0.8.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = 0.6.sp
    ),
    titleMedium = TextStyle(
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        letterSpacing = 0.6.sp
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
        surfaceVariant = palette.chipFill,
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
