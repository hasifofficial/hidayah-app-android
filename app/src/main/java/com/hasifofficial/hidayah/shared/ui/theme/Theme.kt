package com.hasifofficial.hidayah.shared.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.hasifofficial.hidayah.R

/** The iOS asset catalog colours. Use `AppColors.current` in composables. */
@Immutable
data class AppColorPalette(
    val lightGreen: Color,
    val appBackground: Color,
    val backgroundGray: Color,
    val sheetBackground: Color,
    val title: Color,
    val textGray: Color,
    val placeholderGray: Color,
    val mushafGold: Color,
    val isDark: Boolean,
)

val LightAppColors = AppColorPalette(
    lightGreen = Color(0xFF47B881),
    appBackground = Color(0xFFFFFFFF),
    backgroundGray = Color(0xFFF9F9F9),
    sheetBackground = Color(0xFFFFFFFF),
    title = Color(0xFF000000),
    textGray = Color(0xFF8A8A8C),
    placeholderGray = Color(0x33AAAAAA),
    mushafGold = Color(0xFFB5852A),
    isDark = false,
)

val DarkAppColors = AppColorPalette(
    lightGreen = Color(0xFF47B881),
    appBackground = Color(0xFF000000),
    backgroundGray = Color(0xFF3B3B3B),
    sheetBackground = Color(0xFF1C1C1E),
    title = Color(0xFFFFFFFF),
    textGray = Color(0xFF8A8A8C),
    placeholderGray = Color(0x33AAAAAA),
    mushafGold = Color(0xFFE0B85E),
    isDark = true,
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

object AppColors {
    val current: AppColorPalette
        @Composable get() = LocalAppColors.current
}

/** Fonts bundled from the iOS app. */
object AppFonts {
    val amiri = FontFamily(Font(R.font.amiri_regular), Font(R.font.amiri_bold, FontWeight.Bold))
    val kitab = FontFamily(Font(R.font.kitab_regular), Font(R.font.kitab_bold, FontWeight.Bold))
    val uthmanicDouri = FontFamily(Font(R.font.uthmanic_douri))

    /** Draws a surah's calligraphic name from its ligature text; see [surahNameLigature]. */
    val surahName = FontFamily(Font(R.font.surah_name_v2))

    /** "surah001" to "surah114", or null outside that range. */
    fun surahNameLigature(number: Int): String? =
        if (number in 1..114) "surah%03d".format(number) else null
}

@Composable
fun HidayahTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkAppColors else LightAppColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.lightGreen,
            onPrimary = Color.White,
            secondary = palette.lightGreen,
            background = palette.appBackground,
            surface = palette.appBackground,
            surfaceContainer = palette.sheetBackground,
            surfaceContainerLow = palette.sheetBackground,
            surfaceContainerHigh = Color(0xFF2C2C2E),
            onBackground = palette.title,
            onSurface = palette.title,
            onSurfaceVariant = palette.textGray,
            secondaryContainer = palette.lightGreen.copy(alpha = 0.25f),
        )
    } else {
        lightColorScheme(
            primary = palette.lightGreen,
            onPrimary = Color.White,
            secondary = palette.lightGreen,
            background = palette.appBackground,
            surface = palette.appBackground,
            surfaceContainer = palette.backgroundGray,
            surfaceContainerLow = palette.backgroundGray,
            surfaceContainerHigh = Color(0xFFF2F2F7),
            onBackground = palette.title,
            onSurface = palette.title,
            onSurfaceVariant = palette.textGray,
            secondaryContainer = palette.lightGreen.copy(alpha = 0.18f),
        )
    }
    CompositionLocalProvider(LocalAppColors provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
