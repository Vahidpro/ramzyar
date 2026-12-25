package ir.ramzyar.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.ThemeMode

val LocalRamzyarSemanticColors = staticCompositionLocalOf { RamzyarLightSemanticColors }
val LocalRamzyarLanguage = staticCompositionLocalOf { AppLanguage.PERSIAN }

object RamzyarThemeDefaults {
    val semanticColors: RamzyarSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRamzyarSemanticColors.current
}

@Composable
fun RamzyarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    language: AppLanguage = AppLanguage.PERSIAN,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> RamzyarDarkColorScheme
        else -> RamzyarLightColorScheme
    }

    val semanticColors = if (darkTheme) {
        RamzyarDarkSemanticColors
    } else {
        RamzyarLightSemanticColors
    }

    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalRamzyarSemanticColors provides semanticColors,
        LocalRamzyarLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RamzyarTypography,
            content = content
        )
    }
}
