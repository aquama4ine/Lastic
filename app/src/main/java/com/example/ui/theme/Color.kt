package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeStyle
import com.example.data.model.CustomThemeBase
import com.example.data.model.CustomThemeSpec
import androidx.compose.ui.graphics.lerp

// Legacy static fallback tokens (used only outside themed CompositionLocals)
val InkWhite = Color(0xFFFFFFFF)
val InkSoftSurface = Color(0xFFF5F5F5)
val InkSoftFill = Color(0xFFF0F0F0)
val InkBorderGrey = Color(0xFFD4D4D4)
val InkHeading = Color(0xFF000000)
val InkPrimary = Color(0xFF111111)
val InkSecondary = Color(0xFF555555)
val InkMuted = Color(0xFF6E6E6E)
val InkShelfBlack = Color(0xFF6B6B6B)
val InkShelfWhite = Color(0xFFD4D4D4)

val EmberOrange = Color(0xFFFF7A2F)
val EmberShelf = Color(0xFFD95E18)
val EmberSoftTint = Color(0xFFFFE6D6)
val EmberBelly = Color(0xFFFFC233)
val EmberNoteBg = Color(0xFFFFF8E6)
val EmberSuccess = Color(0xFF1E8E3E)
val EmberSuccessBg = Color(0xFFEAF7EE)

@Immutable
data class LasticPalette(
    val background: Color,
    val softSurface: Color,
    val softFill: Color,
    val border: Color,
    val heading: Color,
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val shelfDark: Color,
    val shelfLight: Color,
    val accent: Color,
    val accentShelf: Color,
    val accentSoft: Color,
    val highlightDot: Color,
    val noteBg: Color,
    val onPrimary: Color,
    val onAccent: Color,
    val isDark: Boolean
)

fun paletteFor(
    theme: AppThemeStyle,
    customThemeSpec: CustomThemeSpec = CustomThemeSpec()
): LasticPalette = when (theme) {
    AppThemeStyle.HOLLOW_HALLOWNEST -> LasticPalette(
        background = Color(0xFFFAFBFD),
        softSurface = Color(0xFFF1F4F9),
        softFill = Color(0xFFE8EEF6),
        border = Color(0xFFC5CEDC),
        heading = Color(0xFF11141E),
        primary = Color(0xFF1E2436),
        secondary = Color(0xFF4A5368),
        muted = Color(0xFF626C82),
        shelfDark = Color(0xFF0E111B),
        shelfLight = Color(0xFFC5CEDC),
        accent = Color(0xFF2B9EB3),
        accentShelf = Color(0xFF1B7182),
        accentSoft = Color(0xFFDCF4F8),
        highlightDot = Color(0xFF67D6E6),
        noteBg = Color(0xFFEDF9FB),
        onPrimary = Color(0xFFFFFFFF),
        onAccent = Color(0xFFFFFFFF),
        isDark = false
    )

    AppThemeStyle.INK_EMBER -> LasticPalette(
        background = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF5F5F5),
        softFill = Color(0xFFF0F0F0),
        border = Color(0xFFD4D4D4),
        heading = Color(0xFF000000),
        primary = Color(0xFF111111),
        secondary = Color(0xFF555555),
        muted = Color(0xFF6E6E6E),
        shelfDark = Color(0xFF6B6B6B),
        shelfLight = Color(0xFFD4D4D4),
        accent = Color(0xFFFF7A2F),
        accentShelf = Color(0xFFD95E18),
        accentSoft = Color(0xFFFFE6D6),
        highlightDot = Color(0xFFFFC233),
        noteBg = Color(0xFFFFF8E6),
        onPrimary = Color(0xFFFFFFFF),
        onAccent = Color(0xFFFFFFFF),
        isDark = false
    )

    AppThemeStyle.PAPER_MINT -> LasticPalette(
        background = Color(0xFFF9FCF9),
        softSurface = Color(0xFFEEF7F0),
        softFill = Color(0xFFE3F2E7),
        border = Color(0xFFBBD6C2),
        heading = Color(0xFF0E2014),
        primary = Color(0xFF183823),
        secondary = Color(0xFF3E6149),
        muted = Color(0xFF597A63),
        shelfDark = Color(0xFF0F2416),
        shelfLight = Color(0xFFBBD6C2),
        accent = Color(0xFF21A163),
        accentShelf = Color(0xFF167948),
        accentSoft = Color(0xFFDCF5E7),
        highlightDot = Color(0xFF8BE5B5),
        noteBg = Color(0xFFF0FAF3),
        onPrimary = Color(0xFFFFFFFF),
        onAccent = Color(0xFFFFFFFF),
        isDark = false
    )

    AppThemeStyle.MIKU_CYAN -> LasticPalette(
        background = Color(0xFFF5FCFD),
        softSurface = Color(0xFFE9F8FA),
        softFill = Color(0xFFDAF4F7),
        border = Color(0xFF96D7DF),
        heading = Color(0xFF0D252C),
        primary = Color(0xFF133B46),
        secondary = Color(0xFF2D5E6B),
        muted = Color(0xFF477885),
        shelfDark = Color(0xFF0B2027),
        shelfLight = Color(0xFF88CDD6),
        accent = Color(0xFF00A7B8),
        accentShelf = Color(0xFF007B88),
        accentSoft = Color(0xFFD0F6FA),
        highlightDot = Color(0xFF6CF2FF),
        noteBg = Color(0xFFECFCFD),
        onPrimary = Color(0xFFFFFFFF),
        onAccent = Color(0xFFFFFFFF),
        isDark = false
    )

    AppThemeStyle.SAKURA_CREAM -> LasticPalette(
        background = Color(0xFFFFF9FA),
        softSurface = Color(0xFFFFEFF3),
        softFill = Color(0xFFFFE3EA),
        border = Color(0xFFEABBC7),
        heading = Color(0xFF2E161E),
        primary = Color(0xFF4A2330),
        secondary = Color(0xFF704452),
        muted = Color(0xFF8A5B6A),
        shelfDark = Color(0xFF2E161E),
        shelfLight = Color(0xFFE2ADBA),
        accent = Color(0xFFE3567D),
        accentShelf = Color(0xFFB8395C),
        accentSoft = Color(0xFFFFE1EA),
        highlightDot = Color(0xFFFFB3C7),
        noteBg = Color(0xFFFFF4F7),
        onPrimary = Color(0xFFFFFFFF),
        onAccent = Color(0xFFFFFFFF),
        isDark = false
    )

    AppThemeStyle.HORNET_SILK -> LasticPalette(
        background = Color(0xFFFFFBF8),
        softSurface = Color(0xFFFDF0EF),
        softFill = Color(0xFFF8E1DF),
        border = Color(0xFFE3B9B6),
        heading = Color(0xFF261217),
        primary = Color(0xFF421D26),
        secondary = Color(0xFF6B3D47),
        muted = Color(0xFF855661),
        shelfDark = Color(0xFF261217),
        shelfLight = Color(0xFFDDA5A1),
        accent = Color(0xFFD93855),
        accentShelf = Color(0xFFA7223B),
        accentSoft = Color(0xFFFFE0E6),
        highlightDot = Color(0xFFFF8AA0),
        noteBg = Color(0xFFFFF4F5),
        onPrimary = Color(0xFFFFFFFF),
        onAccent = Color(0xFFFFFFFF),
        isDark = false
    )

    AppThemeStyle.CYBER_ARCADE -> LasticPalette(
        background = Color(0xFF131122),
        softSurface = Color(0xFF1D1A33),
        softFill = Color(0xFF282346),
        border = Color(0xFF463D76),
        heading = Color(0xFFF6F2FF),
        primary = Color(0xFFEAE3FF),
        secondary = Color(0xFFC2B7E6),
        muted = Color(0xFF9488BD),
        shelfDark = Color(0xFF090712),
        shelfLight = Color(0xFF120F24),
        accent = Color(0xFF9B6BFF),
        accentShelf = Color(0xFF6D40D9),
        accentSoft = Color(0xFF2D2152),
        highlightDot = Color(0xFFFFD354),
        noteBg = Color(0xFF211C3D),
        onPrimary = Color(0xFF131122),
        onAccent = Color(0xFFFFFFFF),
        isDark = true
    )

    AppThemeStyle.MIDNIGHT_KNIGHT -> LasticPalette(
        background = Color(0xFF12151E),
        softSurface = Color(0xFF1B202F),
        softFill = Color(0xFF242A3D),
        border = Color(0xFF3A4461),
        heading = Color(0xFFF3F6FC),
        primary = Color(0xFFE4EBF7),
        secondary = Color(0xFFB8C3DA),
        muted = Color(0xFF8B97B3),
        shelfDark = Color(0xFF07090E),
        shelfLight = Color(0xFF0A0C12),
        accent = Color(0xFF56CCE0),
        accentShelf = Color(0xFF3398AA),
        accentSoft = Color(0xFF1B3644),
        highlightDot = Color(0xFFB7F4FC),
        noteBg = Color(0xFF1C2636),
        onPrimary = Color(0xFF12151E),
        onAccent = Color(0xFF0E1721),
        isDark = true
    )

    AppThemeStyle.CUSTOM_THEME -> {
        val acc = Color(customThemeSpec.accentHex)
        val dark = customThemeSpec.base.isDark
        if (dark) {
            LasticPalette(
                background = Color(0xFF11141E),
                softSurface = Color(0xFF1A1F2E),
                softFill = Color(0xFF242A3E),
                border = Color(0xFF3A4360),
                heading = Color(0xFFF5F7FC),
                primary = Color(0xFFE6ECF8),
                secondary = Color(0xFFBAC4DA),
                muted = Color(0xFF8C97B2),
                shelfDark = Color(0xFF07090E),
                shelfLight = Color(0xFF0B0D14),
                accent = acc,
                accentShelf = lerp(acc, Color.Black, 0.28f),
                accentSoft = lerp(Color(0xFF1A1F2E), acc, 0.22f),
                highlightDot = lerp(acc, Color.White, 0.45f),
                noteBg = lerp(Color(0xFF1A1F2E), acc, 0.14f),
                onPrimary = Color(0xFF11141E),
                onAccent = Color(0xFFFFFFFF),
                isDark = true
            )
        } else {
            val (bg, sf, fill, bdr) = when (customThemeSpec.base) {
                CustomThemeBase.WARM_CREAM -> listOf(Color(0xFFFFFCF6), Color(0xFFFBF4E6), Color(0xFFF4E9D4), Color(0xFFDCD0B8))
                CustomThemeBase.MINT_PAPER -> listOf(Color(0xFFF7FCF9), Color(0xFFECF7F0), Color(0xFFE0F1E6), Color(0xFFB9D7C4))
                CustomThemeBase.LAVENDER_MIST -> listOf(Color(0xFFFAF8FF), Color(0xFFF1ECFD), Color(0xFFE6DDF9), Color(0xFFCBBCE8))
                else -> listOf(Color(0xFFFCFDFF), Color(0xFFF2F5FA), Color(0xFFE9EEF6), Color(0xFFC9D2E0))
            }
            LasticPalette(
                background = bg,
                softSurface = sf,
                softFill = fill,
                border = bdr,
                heading = Color(0xFF131722),
                primary = Color(0xFF1D2333),
                secondary = Color(0xFF4D566D),
                muted = Color(0xFF687189),
                shelfDark = Color(0xFF0E121C),
                shelfLight = bdr,
                accent = acc,
                accentShelf = lerp(acc, Color.Black, 0.25f),
                accentSoft = lerp(Color.White, acc, 0.18f),
                highlightDot = lerp(acc, Color.White, 0.45f),
                noteBg = lerp(bg, acc, 0.09f),
                onPrimary = Color(0xFFFFFFFF),
                onAccent = Color(0xFFFFFFFF),
                isDark = false
            )
        }
    }
}
