package ir.ramzyar.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Brand & Semantic Core Colors
val EmeraldTealPrimary = Color(0xFF0E7C66)
val EmeraldTealPrimaryDark = Color(0xFF4DD6B3)
val SoftTealSecondary = Color(0xFF1E5F74)
val SoftTealSecondaryDark = Color(0xFF6BC2DD)
val WarmAmberWarning = Color(0xFFD97706)
val WarmAmberWarningDark = Color(0xFFF59E0B)
val SuccessEmerald = Color(0xFF10B981)
val SuccessEmeraldDark = Color(0xFF34D399)

// Light Neutrals
val LightBackground = Color(0xFFF5F7F8)
val LightSurfaceCard = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFF8FAFB)
val LightSurfaceContainer = Color(0xFFEEF2F4)
val LightSurfaceHigh = Color(0xFFE5ECEF)
val LightSurfaceHighest = Color(0xFFDCE4E7)
val LightOutline = Color(0xFFB7C5CA)
val LightOutlineSubtle = Color(0xFFDCE4E7)
val LightOnSurface = Color(0xFF111A1D)
val LightOnSurfaceVariant = Color(0xFF53656B)

// Dark Neutrals
val DarkBackground = Color(0xFF0D1315)
val DarkSurfaceCard = Color(0xFF151E21)
val DarkSurfaceLow = Color(0xFF121A1D)
val DarkSurfaceContainer = Color(0xFF192428)
val DarkSurfaceHigh = Color(0xFF202D32)
val DarkSurfaceHighest = Color(0xFF27373C)
val DarkOutline = Color(0xFF3A4C52)
val DarkOutlineSubtle = Color(0xFF263438)
val DarkOnSurface = Color(0xFFEAF0F2)
val DarkOnSurfaceVariant = Color(0xFF94A8AF)

val RamzyarLightColorScheme = lightColorScheme(
    primary = EmeraldTealPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6F3EC),
    onPrimaryContainer = Color(0xFF073D32),
    secondary = SoftTealSecondary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7ECF3),
    onSecondaryContainer = Color(0xFF0C3340),
    tertiary = WarmAmberWarning,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurfaceCard,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = EmeraldTealPrimary,
    surfaceContainerLowest = LightSurfaceCard,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    inverseSurface = Color(0xFF1D292D),
    inverseOnSurface = Color(0xFFEFF4F6),
    inversePrimary = EmeraldTealPrimaryDark,
    scrim = Color(0xFF000000)
)

val RamzyarDarkColorScheme = darkColorScheme(
    primary = EmeraldTealPrimaryDark,
    onPrimary = Color(0xFF04382C),
    primaryContainer = Color(0xFF0B5243),
    onPrimaryContainer = Color(0xFFB9F5E5),
    secondary = SoftTealSecondaryDark,
    onSecondary = Color(0xFF073442),
    secondaryContainer = Color(0xFF144657),
    onSecondaryContainer = Color(0xFFC7EBF6),
    tertiary = WarmAmberWarningDark,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurfaceCard,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = EmeraldTealPrimaryDark,
    surfaceContainerLowest = DarkSurfaceCard,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    inverseSurface = Color(0xFFE3ECEF),
    inverseOnSurface = Color(0xFF141D20),
    inversePrimary = EmeraldTealPrimary,
    scrim = Color(0xFF000000)
)

@Immutable
data class RamzyarSemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

val RamzyarLightSemanticColors = RamzyarSemanticColors(
    success = SuccessEmerald,
    successContainer = Color(0xFFD1FAE5),
    onSuccessContainer = Color(0xFF065F46),
    warning = WarmAmberWarning,
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF92400E)
)

val RamzyarDarkSemanticColors = RamzyarSemanticColors(
    success = SuccessEmeraldDark,
    successContainer = Color(0xFF083A2C),
    onSuccessContainer = Color(0xFFA7F3D0),
    warning = WarmAmberWarningDark,
    warningContainer = Color(0xFF422806),
    onWarningContainer = Color(0xFFFCD34D)
)
