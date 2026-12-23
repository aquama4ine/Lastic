package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.model.AppLogoStyle
import com.example.data.model.AppThemeStyle
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomThemeSpec
import com.example.data.model.MascotStyle

@Immutable
data class EmberA11ySettings(
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false
)

@Immutable
data class LasticVisualStyle(
    val mascot: MascotStyle = MascotStyle.HOLLOW_BUG,
    val customSpec: CustomMascotSpec = CustomMascotSpec(),
    val logo: AppLogoStyle = AppLogoStyle.HOLLOW_CREST,
    val customLogoSpec: CustomLogoSpec = CustomLogoSpec(),
    val galleryMascotPath: String = "",
    val galleryMascotRevision: Int = 0,
    val galleryLogoPath: String = "",
    val galleryLogoRevision: Int = 0
)

val LocalEmberA11y = staticCompositionLocalOf { EmberA11ySettings() }
val LocalLasticPalette = staticCompositionLocalOf { paletteFor(AppThemeStyle.HOLLOW_HALLOWNEST) }
val LocalLasticStyle = staticCompositionLocalOf { LasticVisualStyle() }
val LocalSoundEngine = staticCompositionLocalOf<SoundEngine?> { null }

val EmberShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun EmberProtocolTheme(
    highContrast: Boolean = false,
    reduceMotion: Boolean = false,
    themeStyle: AppThemeStyle = AppThemeStyle.HOLLOW_HALLOWNEST,
    customThemeSpec: CustomThemeSpec = CustomThemeSpec(),
    mascotStyle: MascotStyle = MascotStyle.HOLLOW_BUG,
    customMascotSpec: CustomMascotSpec = CustomMascotSpec(),
    logoStyle: AppLogoStyle = AppLogoStyle.HOLLOW_CREST,
    customLogoSpec: CustomLogoSpec = CustomLogoSpec(),
    galleryMascotPath: String = "",
    galleryMascotRevision: Int = 0,
    galleryLogoPath: String = "",
    galleryLogoRevision: Int = 0,
    soundEngine: SoundEngine? = null,
    content: @Composable () -> Unit
) {
    val basePalette = paletteFor(themeStyle, customThemeSpec)
    val palette = if (highContrast) {
        if (basePalette.isDark) {
            basePalette.copy(
                border = basePalette.heading,
                shelfLight = basePalette.heading,
                secondary = basePalette.heading
            )
        } else {
            basePalette.copy(
                heading = InkHeading,
                border = InkHeading,
                shelfLight = InkHeading,
                secondary = InkHeading
            )
        }
    } else {
        basePalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.softFill,
            onPrimaryContainer = palette.heading,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.heading,
            tertiary = palette.highlightDot,
            onTertiary = palette.onAccent,
            background = palette.background,
            onBackground = palette.heading,
            surface = palette.softSurface,
            onSurface = palette.heading,
            surfaceVariant = palette.softFill,
            onSurfaceVariant = palette.secondary,
            outline = palette.border,
            outlineVariant = palette.softFill,
            error = palette.accent,
            onError = palette.onAccent
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.softFill,
            onPrimaryContainer = palette.heading,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.heading,
            tertiary = palette.highlightDot,
            onTertiary = palette.heading,
            background = palette.background,
            onBackground = palette.heading,
            surface = palette.background,
            onSurface = palette.primary,
            surfaceVariant = palette.softSurface,
            onSurfaceVariant = palette.secondary,
            outline = palette.border,
            outlineVariant = palette.softFill,
            error = palette.heading,
            onError = palette.onPrimary
        )
    }

    CompositionLocalProvider(
        LocalEmberA11y provides EmberA11ySettings(
            highContrast = highContrast,
            reduceMotion = reduceMotion
        ),
        LocalLasticPalette provides palette,
        LocalLasticStyle provides LasticVisualStyle(
            mascot = mascotStyle,
            customSpec = customMascotSpec,
            logo = logoStyle,
            customLogoSpec = customLogoSpec,
            galleryMascotPath = galleryMascotPath,
            galleryMascotRevision = galleryMascotRevision,
            galleryLogoPath = galleryLogoPath,
            galleryLogoRevision = galleryLogoRevision
        ),
        LocalSoundEngine provides soundEngine
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EmberTypography,
            shapes = EmberShapes,
            content = content
        )
    }
}
