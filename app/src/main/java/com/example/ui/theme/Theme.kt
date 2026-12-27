package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.data.AppFontStyle
import com.example.data.AppThemeMode
import com.example.data.AppThemePreset

val LocalHasWallpaper = compositionLocalOf { false }

private val ForestLightScheme = lightColorScheme(
    primary = ForestSage,
    onPrimary = Color.White,
    primaryContainer = SageWash,
    onPrimaryContainer = DeepSageInk,
    secondary = TerracottaClay,
    onSecondary = Color.White,
    secondaryContainer = TerracottaWash,
    onSecondaryContainer = DeepClayInk,
    tertiary = OchreGold,
    onTertiary = Color.White,
    tertiaryContainer = OchreWash,
    onTertiaryContainer = DeepOchreInk,
    background = LinenPaper,
    onBackground = CrispInk,
    surface = LinenPaper,
    onSurface = CrispInk,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = MutedInk,
    surfaceContainerLow = WarmParchment,
    surfaceContainer = SoftOat,
    surfaceContainerHigh = Color(0xFFE3D9C8),
    outline = SubtleHairline,
    outlineVariant = Color(0xFFE6DEC9),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorWash,
    onErrorContainer = Color(0xFF4F1010)
)

private val ForestDarkScheme = darkColorScheme(
    primary = SoftSageDark,
    onPrimary = ForestSageDark,
    primaryContainer = SageContainerDark,
    onPrimaryContainer = SageWash,
    secondary = SoftTerracottaDark,
    onSecondary = Color(0xFF3E180B),
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = TerracottaWash,
    tertiary = SoftOchreDark,
    onTertiary = Color(0xFF342204),
    tertiaryContainer = OchreContainerDark,
    onTertiaryContainer = OchreWash,
    background = MidnightInk,
    onBackground = WarmCreamText,
    surface = MidnightInk,
    onSurface = WarmCreamText,
    surfaceVariant = CharcoalJournal,
    onSurfaceVariant = WarmStoneText,
    surfaceContainerLow = CharcoalJournal,
    surfaceContainer = ElevatedParchmentDark,
    surfaceContainerHigh = Color(0xFF36322C),
    outline = DarkHairline,
    outlineVariant = Color(0xFF312D26),
    error = SoftRoseErrorDark,
    onError = Color(0xFF471212),
    errorContainer = RoseErrorContainerDark,
    onErrorContainer = RoseErrorWash
)

private val OceanLightScheme = lightColorScheme(
    primary = Color(0xFF1F6B88),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2ECF6),
    onPrimaryContainer = Color(0xFF0A3343),
    secondary = Color(0xFF3C8D93),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EFF1),
    onSecondaryContainer = Color(0xFF103B3F),
    tertiary = Color(0xFFC27A3B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6E3CE),
    onTertiaryContainer = Color(0xFF4A2A0A),
    background = Color(0xFFF5F8FA),
    onBackground = Color(0xFF162028),
    surface = Color(0xFFF5F8FA),
    onSurface = Color(0xFF162028),
    surfaceVariant = Color(0xFFEAF1F5),
    onSurfaceVariant = Color(0xFF4B5C68),
    surfaceContainerLow = Color(0xFFEBF2F6),
    surfaceContainer = Color(0xFFE1EBF0),
    surfaceContainerHigh = Color(0xFFD6E2E9),
    outline = Color(0xFFC2D2DC),
    outlineVariant = Color(0xFFD5E1E8),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorWash,
    onErrorContainer = Color(0xFF4F1010)
)

private val OceanDarkScheme = darkColorScheme(
    primary = Color(0xFF7ECAE8),
    onPrimary = Color(0xFF063244),
    primaryContainer = Color(0xFF164A5F),
    onPrimaryContainer = Color(0xFFD2ECF6),
    secondary = Color(0xFF83CFD4),
    onSecondary = Color(0xFF0A373A),
    secondaryContainer = Color(0xFF204D51),
    onSecondaryContainer = Color(0xFFD5EFF1),
    tertiary = Color(0xFFE8B47D),
    onTertiary = Color(0xFF3F2307),
    tertiaryContainer = Color(0xFF5D3A17),
    onTertiaryContainer = Color(0xFFF6E3CE),
    background = Color(0xFF10181E),
    onBackground = Color(0xFFE8F0F4),
    surface = Color(0xFF10181E),
    onSurface = Color(0xFFE8F0F4),
    surfaceVariant = Color(0xFF19242C),
    onSurfaceVariant = Color(0xFF9EB0BC),
    surfaceContainerLow = Color(0xFF17222A),
    surfaceContainer = Color(0xFF1E2B34),
    surfaceContainerHigh = Color(0xFF283641),
    outline = Color(0xFF3B4D5A),
    outlineVariant = Color(0xFF283640),
    error = SoftRoseErrorDark,
    onError = Color(0xFF471212),
    errorContainer = RoseErrorContainerDark,
    onErrorContainer = RoseErrorWash
)

private val TerracottaLightScheme = lightColorScheme(
    primary = Color(0xFFB8543F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF8DDD5),
    onPrimaryContainer = Color(0xFF4C190E),
    secondary = Color(0xFFD2873A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF9E6CE),
    onSecondaryContainer = Color(0xFF4A2B07),
    tertiary = Color(0xFF5D7A5B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDEBD9),
    onTertiaryContainer = Color(0xFF1D341C),
    background = Color(0xFFFAF5F2),
    onBackground = Color(0xFF261915),
    surface = Color(0xFFFAF5F2),
    onSurface = Color(0xFF261915),
    surfaceVariant = Color(0xFFF3E9E3),
    onSurfaceVariant = Color(0xFF6B554D),
    surfaceContainerLow = Color(0xFFF4EAE4),
    surfaceContainer = Color(0xFFECE0D8),
    surfaceContainerHigh = Color(0xFFE3D4CA),
    outline = Color(0xFFD6C2B7),
    outlineVariant = Color(0xFFE8D8CF),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorWash,
    onErrorContainer = Color(0xFF4F1010)
)

private val TerracottaDarkScheme = darkColorScheme(
    primary = Color(0xFFF09D89),
    onPrimary = Color(0xFF4D1A0E),
    primaryContainer = Color(0xFF773121),
    onPrimaryContainer = Color(0xFFF8DDD5),
    secondary = Color(0xFFEBB87B),
    onSecondary = Color(0xFF402505),
    secondaryContainer = Color(0xFF633E14),
    onSecondaryContainer = Color(0xFFF9E6CE),
    tertiary = Color(0xFFA6C8A3),
    onTertiary = Color(0xFF193018),
    tertiaryContainer = Color(0xFF334E31),
    onTertiaryContainer = Color(0xFFDDEBD9),
    background = Color(0xFF1B1412),
    onBackground = Color(0xFFF5EAE5),
    surface = Color(0xFF1B1412),
    onSurface = Color(0xFFF5EAE5),
    surfaceVariant = Color(0xFF271E1B),
    onSurfaceVariant = Color(0xFFBDA8A0),
    surfaceContainerLow = Color(0xFF241C19),
    surfaceContainer = Color(0xFF2E2420),
    surfaceContainerHigh = Color(0xFF392E29),
    outline = Color(0xFF52433D),
    outlineVariant = Color(0xFF382C27),
    error = SoftRoseErrorDark,
    onError = Color(0xFF471212),
    errorContainer = RoseErrorContainerDark,
    onErrorContainer = RoseErrorWash
)

private val LavenderLightScheme = lightColorScheme(
    primary = Color(0xFF6B4E9B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DDFB),
    onPrimaryContainer = Color(0xFF2A164A),
    secondary = Color(0xFF9C5E8C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5DEF0),
    onSecondaryContainer = Color(0xFF421839),
    tertiary = Color(0xFF3F7D75),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD4EFEA),
    onTertiaryContainer = Color(0xFF113732),
    background = Color(0xFFF8F6FB),
    onBackground = Color(0xFF1E1926),
    surface = Color(0xFFF8F6FB),
    onSurface = Color(0xFF1E1926),
    surfaceVariant = Color(0xFFEEEAF4),
    onSurfaceVariant = Color(0xFF5C546B),
    surfaceContainerLow = Color(0xFFF0ECF6),
    surfaceContainer = Color(0xFFE7E1F0),
    surfaceContainerHigh = Color(0xFFDED6E9),
    outline = Color(0xFFCBC1DA),
    outlineVariant = Color(0xFFE1DAEB),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorWash,
    onErrorContainer = Color(0xFF4F1010)
)

private val LavenderDarkScheme = darkColorScheme(
    primary = Color(0xFFCBB6F5),
    onPrimary = Color(0xFF321A5A),
    primaryContainer = Color(0xFF4C3378),
    onPrimaryContainer = Color(0xFFE9DDFB),
    secondary = Color(0xFFE2A8D3),
    onSecondary = Color(0xFF43183A),
    secondaryContainer = Color(0xFF663459),
    onSecondaryContainer = Color(0xFFF5DEF0),
    tertiary = Color(0xFF8BD0C6),
    onTertiary = Color(0xFF0E3732),
    tertiaryContainer = Color(0xFF21524B),
    onTertiaryContainer = Color(0xFFD4EFEA),
    background = Color(0xFF15121B),
    onBackground = Color(0xFFF0ECF6),
    surface = Color(0xFF15121B),
    onSurface = Color(0xFFF0ECF6),
    surfaceVariant = Color(0xFF211C2A),
    onSurfaceVariant = Color(0xFFB3A9C4),
    surfaceContainerLow = Color(0xFF1E1926),
    surfaceContainer = Color(0xFF272132),
    surfaceContainerHigh = Color(0xFF322B3F),
    outline = Color(0xFF4B425B),
    outlineVariant = Color(0xFF302A3C),
    error = SoftRoseErrorDark,
    onError = Color(0xFF471212),
    errorContainer = RoseErrorContainerDark,
    onErrorContainer = RoseErrorWash
)

private val AmberLightScheme = lightColorScheme(
    primary = Color(0xFFB5721A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF9E5C5),
    onPrimaryContainer = Color(0xFF452804),
    secondary = Color(0xFF5D7A48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFECCF),
    onSecondaryContainer = Color(0xFF1E3211),
    tertiary = Color(0xFFB65847),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF8DFD9),
    onTertiaryContainer = Color(0xFF4A1910),
    background = Color(0xFFFAF7F0),
    onBackground = Color(0xFF241E14),
    surface = Color(0xFFFAF7F0),
    onSurface = Color(0xFF241E14),
    surfaceVariant = Color(0xFFF2ECE0),
    onSurfaceVariant = Color(0xFF665C4B),
    surfaceContainerLow = Color(0xFFF3EDE1),
    surfaceContainer = Color(0xFFEBE3D3),
    surfaceContainerHigh = Color(0xFFE2D8C4),
    outline = Color(0xFFD4C8B2),
    outlineVariant = Color(0xFFE6DEC9),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorWash,
    onErrorContainer = Color(0xFF4F1010)
)

private val AmberDarkScheme = darkColorScheme(
    primary = Color(0xFFF0BC72),
    onPrimary = Color(0xFF432603),
    primaryContainer = Color(0xFF6D430D),
    onPrimaryContainer = Color(0xFFF9E5C5),
    secondary = Color(0xFFAEC998),
    onSecondary = Color(0xFF1F3312),
    secondaryContainer = Color(0xFF39502A),
    onSecondaryContainer = Color(0xFFDFECCF),
    tertiary = Color(0xFFECA193),
    onTertiary = Color(0xFF4B1A11),
    tertiaryContainer = Color(0xFF703125),
    onTertiaryContainer = Color(0xFFF8DFD9),
    background = Color(0xFF1A1610),
    onBackground = Color(0xFFF4EDE0),
    surface = Color(0xFF1A1610),
    onSurface = Color(0xFFF4EDE0),
    surfaceVariant = Color(0xFF262017),
    onSurfaceVariant = Color(0xFFBDB29F),
    surfaceContainerLow = Color(0xFF231D15),
    surfaceContainer = Color(0xFF2D261C),
    surfaceContainerHigh = Color(0xFF383024),
    outline = Color(0xFF514738),
    outlineVariant = Color(0xFF352E23),
    error = SoftRoseErrorDark,
    onError = Color(0xFF471212),
    errorContainer = RoseErrorContainerDark,
    onErrorContainer = RoseErrorWash
)

private val JadeLightScheme = lightColorScheme(
    primary = Color(0xFF167A5B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF2E5),
    onPrimaryContainer = Color(0xFF053827),
    secondary = Color(0xFF3D6E8F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E9F6),
    onSecondaryContainer = Color(0xFF103147),
    tertiary = Color(0xFF9F6A34),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5E3CF),
    onTertiaryContainer = Color(0xFF422709),
    background = Color(0xFFF4F9F6),
    onBackground = Color(0xFF14211C),
    surface = Color(0xFFF4F9F6),
    onSurface = Color(0xFF14211C),
    surfaceVariant = Color(0xFFE7F0EC),
    onSurfaceVariant = Color(0xFF485E56),
    surfaceContainerLow = Color(0xFFE9F2EE),
    surfaceContainer = Color(0xFFDFEAE5),
    surfaceContainerHigh = Color(0xFFD4E2DC),
    outline = Color(0xFFBDD0C8),
    outlineVariant = Color(0xFFD4E2DC),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseErrorWash,
    onErrorContainer = Color(0xFF4F1010)
)

private val JadeDarkScheme = darkColorScheme(
    primary = Color(0xFF70D8B5),
    onPrimary = Color(0xFF043827),
    primaryContainer = Color(0xFF0E553F),
    onPrimaryContainer = Color(0xFFCFF2E5),
    secondary = Color(0xFF95C4E3),
    onSecondary = Color(0xFF0E3046),
    secondaryContainer = Color(0xFF234A64),
    onSecondaryContainer = Color(0xFFD6E9F6),
    tertiary = Color(0xFFE4B483),
    onTertiary = Color(0xFF3E2408),
    tertiaryContainer = Color(0xFF5D3C19),
    onTertiaryContainer = Color(0xFFF5E3CF),
    background = Color(0xFF0F1815),
    onBackground = Color(0xFFE6F2EC),
    surface = Color(0xFF0F1815),
    onSurface = Color(0xFFE6F2EC),
    surfaceVariant = Color(0xFF182520),
    onSurfaceVariant = Color(0xFF9BB4AA),
    surfaceContainerLow = Color(0xFF16221D),
    surfaceContainer = Color(0xFF1E2D27),
    surfaceContainerHigh = Color(0xFF283932),
    outline = Color(0xFF3B5148),
    outlineVariant = Color(0xFF263730),
    error = SoftRoseErrorDark,
    onError = Color(0xFF471212),
    errorContainer = RoseErrorContainerDark,
    onErrorContainer = RoseErrorWash
)

fun parseAccentHex(hex: String, fallback: Color = ForestSage): Color {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLongOrNull(16) ?: return fallback
    return when (clean.length) {
        6 -> Color(0xFF000000 or parsed)
        8 -> Color(parsed)
        else -> fallback
    }
}

fun colorToHexRgb(color: Color): String {
    val argb = color.toArgb() and 0x00FFFFFF
    return "#%06X".format(argb)
}

private fun deriveCustomLightScheme(seed: Color): ColorScheme {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1].coerceIn(0.25f, 0.85f)
    val primary = Color.hsv(hue, sat, hsv[2].coerceIn(0.32f, 0.62f))
    val primaryContainer = Color.hsv(hue, (sat * 0.28f).coerceIn(0.08f, 0.28f), 0.94f)
    val onPrimaryContainer = Color.hsv(hue, (sat * 0.9f).coerceAtMost(0.9f), 0.24f)
    val secondaryHue = (hue + 38f) % 360f
    val secondary = Color.hsv(secondaryHue, (sat * 0.78f).coerceIn(0.22f, 0.72f), 0.52f)
    val secondaryContainer = Color.hsv(secondaryHue, 0.20f, 0.93f)
    val onSecondaryContainer = Color.hsv(secondaryHue, 0.72f, 0.24f)
    val tertiaryHue = (hue + 145f) % 360f
    val tertiary = Color.hsv(tertiaryHue, (sat * 0.65f).coerceIn(0.20f, 0.65f), 0.48f)
    val tertiaryContainer = Color.hsv(tertiaryHue, 0.18f, 0.93f)
    val onTertiaryContainer = Color.hsv(tertiaryHue, 0.68f, 0.24f)
    val bg = Color.hsv(hue, 0.04f, 0.98f)
    val surfLow = Color.hsv(hue, 0.06f, 0.95f)
    val surf = Color.hsv(hue, 0.07f, 0.92f)
    val surfHigh = Color.hsv(hue, 0.08f, 0.89f)
    val outline = Color.hsv(hue, 0.10f, 0.78f)
    val outlineVar = Color.hsv(hue, 0.08f, 0.86f)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = bg,
        onBackground = Color(0xFF1B1C1B),
        surface = bg,
        onSurface = Color(0xFF1B1C1B),
        surfaceVariant = surfLow,
        onSurfaceVariant = Color(0xFF535856),
        surfaceContainerLow = surfLow,
        surfaceContainer = surf,
        surfaceContainerHigh = surfHigh,
        outline = outline,
        outlineVariant = outlineVar,
        error = RoseError,
        onError = Color.White,
        errorContainer = RoseErrorWash,
        onErrorContainer = Color(0xFF4F1010)
    )
}

private fun deriveCustomDarkScheme(seed: Color): ColorScheme {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1].coerceIn(0.25f, 0.82f)
    val primary = Color.hsv(hue, (sat * 0.55f).coerceIn(0.24f, 0.55f), 0.88f)
    val onPrimary = Color.hsv(hue, (sat * 0.9f).coerceAtMost(0.9f), 0.22f)
    val primaryContainer = Color.hsv(hue, (sat * 0.72f).coerceIn(0.28f, 0.72f), 0.34f)
    val onPrimaryContainer = Color.hsv(hue, 0.22f, 0.95f)
    val secondaryHue = (hue + 38f) % 360f
    val secondary = Color.hsv(secondaryHue, 0.44f, 0.85f)
    val onSecondary = Color.hsv(secondaryHue, 0.75f, 0.20f)
    val secondaryContainer = Color.hsv(secondaryHue, 0.55f, 0.32f)
    val onSecondaryContainer = Color.hsv(secondaryHue, 0.22f, 0.94f)
    val tertiaryHue = (hue + 145f) % 360f
    val tertiary = Color.hsv(tertiaryHue, 0.42f, 0.84f)
    val onTertiary = Color.hsv(tertiaryHue, 0.72f, 0.20f)
    val tertiaryContainer = Color.hsv(tertiaryHue, 0.52f, 0.30f)
    val onTertiaryContainer = Color.hsv(tertiaryHue, 0.20f, 0.94f)
    val bg = Color.hsv(hue, 0.14f, 0.09f)
    val surfLow = Color.hsv(hue, 0.14f, 0.13f)
    val surf = Color.hsv(hue, 0.15f, 0.16f)
    val surfHigh = Color.hsv(hue, 0.15f, 0.21f)
    val outline = Color.hsv(hue, 0.14f, 0.33f)
    val outlineVar = Color.hsv(hue, 0.14f, 0.22f)
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = bg,
        onBackground = Color(0xFFECEFE9),
        surface = bg,
        onSurface = Color(0xFFECEFE9),
        surfaceVariant = surfLow,
        onSurfaceVariant = Color(0xFFAAB2AC),
        surfaceContainerLow = surfLow,
        surfaceContainer = surf,
        surfaceContainerHigh = surfHigh,
        outline = outline,
        outlineVariant = outlineVar,
        error = SoftRoseErrorDark,
        onError = Color(0xFF471212),
        errorContainer = RoseErrorContainerDark,
        onErrorContainer = RoseErrorWash
    )
}

val DayleafShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DayleafTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    themePreset: AppThemePreset = AppThemePreset.FOREST_SAGE,
    customAccentHex: String = "#3A6B52",
    fontStyle: AppFontStyle = AppFontStyle.EDITORIAL,
    hasWallpaper: Boolean = false,
    darkTheme: Boolean = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    },
    content: @Composable () -> Unit
) {
    val colorScheme = when (themePreset) {
        AppThemePreset.FOREST_SAGE -> if (darkTheme) ForestDarkScheme else ForestLightScheme
        AppThemePreset.OCEAN_SLATE -> if (darkTheme) OceanDarkScheme else OceanLightScheme
        AppThemePreset.TERRACOTTA_ROSE -> if (darkTheme) TerracottaDarkScheme else TerracottaLightScheme
        AppThemePreset.LAVENDER_DUSK -> if (darkTheme) LavenderDarkScheme else LavenderLightScheme
        AppThemePreset.AMBER_HARVEST -> if (darkTheme) AmberDarkScheme else AmberLightScheme
        AppThemePreset.MIDNIGHT_EMERALD -> if (darkTheme) JadeDarkScheme else JadeLightScheme
        AppThemePreset.CUSTOM -> {
            val seed = parseAccentHex(customAccentHex, ForestSage)
            if (darkTheme) deriveCustomDarkScheme(seed) else deriveCustomLightScheme(seed)
        }
    }

    val typography = remember(fontStyle) { typographyForFontStyle(fontStyle) }

    CompositionLocalProvider(LocalHasWallpaper provides hasWallpaper) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DayleafShapes,
            content = content
        )
    }
}
