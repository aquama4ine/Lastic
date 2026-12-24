package com.example.data.model

enum class UnlockTier {
    FREE,
    COINS_OR_ADS,
    PAID_ONLY
}

enum class MascotStyle(
    val key: String,
    val title: String,
    val subtitle: String,
    val priceUsd: Double,
    val category: String,
    val unlockTier: UnlockTier = if (priceUsd <= 0.0) UnlockTier.FREE else UnlockTier.COINS_OR_ADS,
    val explicitCoinPrice: Int = 0
) {
    HOLLOW_BUG(
        key = "hollow_bug",
        title = "Lumen Beetle",
        subtitle = "Alabaster beetle carapace, curl-glow antennae & woven capelet",
        priceUsd = 0.0,
        category = "Classic",
        unlockTier = UnlockTier.FREE
    ),
    BABY_HORNET(
        key = "baby_hornet",
        title = "Crimson Needle",
        subtitle = "Pointed silk mask, bright crimson cloak & mini silver pin",
        priceUsd = 1.99,
        category = "Classic",
        unlockTier = UnlockTier.PAID_ONLY
    ),
    MIKU_IDOL(
        key = "miku_idol",
        title = "Miku — Cyan Idol",
        subtitle = "Chibi twin-tail idol bursting with rhythm, music & upbeat encouragement",
        priceUsd = 1.99,
        category = "Anime Girls",
        unlockTier = UnlockTier.COINS_OR_ADS,
        explicitCoinPrice = 500
    ),
    TETO_DRILL(
        key = "teto_drill",
        title = "Teto — Pearto Diva",
        subtitle = "Iconic Pearto Teto with cheeky banter, sass & baguette energy",
        priceUsd = 1.99,
        category = "Anime Girls",
        unlockTier = UnlockTier.COINS_OR_ADS,
        explicitCoinPrice = 480
    ),
    WAGURI_SWEET(
        key = "waguri_sweet",
        title = "Waguri — Sweet Ribbon",
        subtitle = "Gentle chibi Waguri cheering you on with warmth & sincerity",
        priceUsd = 1.99,
        category = "Anime Girls",
        unlockTier = UnlockTier.COINS_OR_ADS,
        explicitCoinPrice = 460
    ),
    REM_MAID(
        key = "rem_maid",
        title = "Rem — Sky Maid",
        subtitle = "Devoted sky-blue maid who helps you stand up from zero when you stumble",
        priceUsd = 2.49,
        category = "Anime Girls",
        unlockTier = UnlockTier.PAID_ONLY
    ),
    BEAKO_LIBRARY(
        key = "beako_library",
        title = "Beako — Library Spirit",
        subtitle = "Pouty tsundere Beatrice who scolds you when you slip, I suppose",
        priceUsd = 1.99,
        category = "Anime Girls",
        unlockTier = UnlockTier.COINS_OR_ADS,
        explicitCoinPrice = 520
    ),
    CUSTOM_MASCOT(
        key = "custom_mascot",
        title = "Custom Mascot Studio",
        subtitle = "Craft your own bug, bunny, kitty or anime companion (Free studio!)",
        priceUsd = 0.0,
        category = "Custom Studio",
        unlockTier = UnlockTier.FREE
    ),
    GALLERY_MASCOT(
        key = "gallery_mascot",
        title = "Gallery Photo Buddy",
        subtitle = "Upload any photo, pet or meme from your gallery as your companion",
        priceUsd = 2.99,
        category = "Custom Studio",
        unlockTier = UnlockTier.PAID_ONLY
    );

    val isFree: Boolean get() = unlockTier == UnlockTier.FREE
    val isPaidOnly: Boolean get() = unlockTier == UnlockTier.PAID_ONLY
    val priceLabel: String get() = if (isFree) "FREE" else "$${"%.2f".format(priceUsd)}"
    val coinPrice: Int
        get() = when {
            isFree || isPaidOnly -> 0
            explicitCoinPrice > 0 -> explicitCoinPrice
            priceUsd >= 1.9 -> 480
            priceUsd >= 1.4 -> 360
            else -> 300
        }
    val adsRequired: Int
        get() = if (unlockTier == UnlockTier.COINS_OR_ADS) 10 else 0

    companion object {
        fun fromKey(key: String?): MascotStyle =
            entries.firstOrNull { it.key == key } ?: HOLLOW_BUG
    }
}

enum class CustomBaseShape(val key: String, val label: String) {
    HOLLOW_BUG("bug", "Beetle"),
    ANIME_CHIBI("anime", "Chibi"),
    FLOPPY_BUNNY("bunny", "Bunny"),
    CHUBBY_KITTY("kitty", "Kitty"),
    BEAR_CUB("bear", "Bear"),
    FROGGY_PAL("frog", "Frog"),
    GHOST_BLOB("ghost", "Ghost"),
    STAR_SPRITE("star", "Star");

    companion object {
        fun fromKey(key: String?): CustomBaseShape =
            entries.firstOrNull { it.key == key } ?: HOLLOW_BUG
    }
}

enum class CustomEyeStyle(val key: String, val label: String) {
    HOLLOW_VOID("void", "Void Oval"),
    SPARKLE_ANIME("sparkle", "Sparkle"),
    SLEEPY_COZY("cozy", "Cozy"),
    STAR_EYES("star", "Starry"),
    WINK_CHEER("wink", "Wink"),
    HEART_EYES("heart", "Hearts"),
    PIXEL_DOTS("dots", "Tiny Dots"),
    HAPPY_ARCS("happy", "Smile Arcs");

    companion object {
        fun fromKey(key: String?): CustomEyeStyle =
            entries.firstOrNull { it.key == key } ?: HOLLOW_VOID
    }
}

enum class CustomMouthStyle(val key: String, val label: String) {
    AUTO_MOOD("auto", "Auto Mood"),
    SWEET_SMILE("smile", "Smile"),
    CAT_W("cat", "Cat :3"),
    OPEN_YAY("yay", "Yay D"),
    TINY_O("tiny_o", "Tiny o"),
    SMIRK_CHEEK("smirk", "Smirk"),
    NONE("none", "None");

    companion object {
        fun fromKey(key: String?): CustomMouthStyle =
            entries.firstOrNull { it.key == key } ?: AUTO_MOOD
    }
}

enum class CustomBlushStyle(val key: String, val label: String) {
    SOFT_OVAL("oval", "Soft Blush"),
    NONE("none", "None"),
    FRECKLES("freckles", "Freckles"),
    ANIME_LINES("lines", "Lines"),
    HEARTS("hearts", "Hearts"),
    BANDAGE("bandage", "Bandage");

    companion object {
        fun fromKey(key: String?): CustomBlushStyle =
            entries.firstOrNull { it.key == key } ?: SOFT_OVAL
    }
}

enum class CustomOutfitStyle(val key: String, val label: String) {
    COZY_CLOAK("cloak", "Cloak"),
    HOODIE("hoodie", "Hoodie"),
    SCARF_WRAP("scarf", "Scarf"),
    SAILOR_BOW("bow", "Ribbon Bow"),
    CAPE_MANTLE("cape", "Star Cape"),
    FLOATING_BLOB("float", "Floaty");

    companion object {
        fun fromKey(key: String?): CustomOutfitStyle =
            entries.firstOrNull { it.key == key } ?: COZY_CLOAK
    }
}

enum class CustomAuraStyle(val key: String, val label: String, val coinPrice: Int = 0) {
    NONE("none", "None", 0),
    SOFT_GLOW("glow", "Halo Glow", 0),
    SPARKLES("sparkles", "Sparkles", 0),
    FLOATING_HEARTS("hearts", "Hearts", 80),
    SAKURA_PETALS("petals", "Petals", 100),
    ORBIT_RINGS("orbits", "Orbit Rings", 130);

    val isFree: Boolean get() = coinPrice <= 0
    val partKey: String get() = "aura:$key"

    companion object {
        fun fromKey(key: String?): CustomAuraStyle =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class CustomFaceGear(val key: String, val label: String, val coinPrice: Int = 0) {
    NONE("none", "None", 0),
    ROUND_GLASSES("glasses", "Glasses", 0),
    STAR_CLIP("star_clip", "Star Clip", 0),
    COOL_SHADES("shades", "Shades", 90),
    MINI_HALO("halo", "Mini Halo", 120),
    MUSIC_PHONES("phones", "Headphones", 140);

    val isFree: Boolean get() = coinPrice <= 0
    val partKey: String get() = "face:$key"

    companion object {
        fun fromKey(key: String?): CustomFaceGear =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class CustomAccessory(val key: String, val label: String, val coinPrice: Int = 0) {
    NONE("none", "None", 0),
    VESSEL_HORNS("horns", "Glow Antennae", 0),
    CAT_EARS("ears", "Kitty Ears", 0),
    BEAR_EARS("bear_ears", "Bear Ears", 0),
    FLOWER_SPROUT("sprout", "Clover Sprout", 0),
    BLACK_HEADBAND("headband", "Ribbon Band", 90),
    WIZARD_HAT("wizard_hat", "Tiny Hat", 120),
    HORNET_HORNS("hornet_horns", "Silk Horns", 140),
    TWIN_PIGTAILS("twintails", "Twin Pigtails", 180),
    TINY_CROWN("crown", "Mini Crown", 220);

    val isFree: Boolean get() = coinPrice <= 0

    companion object {
        fun fromKey(key: String?): CustomAccessory =
            entries.firstOrNull { it.key == key } ?: VESSEL_HORNS
    }
}

data class CustomColorOption(
    val hex: Long,
    val label: String,
    val coinPrice: Int = 0
) {
    val key: String get() = "color_${hex.toString(16)}"
    val isFree: Boolean get() = coinPrice <= 0
}

object CustomCreatorCatalog {
    val shellColors = listOf(
        CustomColorOption(0xFFF7F7FAL, "Alabaster", 0),
        CustomColorOption(0xFFFFE5DCL, "Peach Cream", 0),
        CustomColorOption(0xFFD9AE89L, "Warm Caramel", 0),
        CustomColorOption(0xFFB7E4C7L, "Matcha Mint", 0),
        CustomColorOption(0xFFCDE7FAL, "Sky Mochi", 0),
        CustomColorOption(0xFF37C7C0L, "Idol Turquoise", 100),
        CustomColorOption(0xFF211B2EL, "Midnight Plum", 110),
        CustomColorOption(0xFFFFD885L, "Starlight Gold", 120)
    )

    val cloakColors = listOf(
        CustomColorOption(0xFF2E354CL, "Slate Indigo", 0),
        CustomColorOption(0xFF47B385L, "Matcha Sage", 0),
        CustomColorOption(0xFFF4F6FAL, "Frost White", 0),
        CustomColorOption(0xFF4A90D9L, "Denim Sky", 0),
        CustomColorOption(0xFFE84F82L, "Crimson Silk", 100),
        CustomColorOption(0xFF171923L, "Obsidian Void", 110),
        CustomColorOption(0xFF7B5EA7L, "Royal Violet", 130)
    )

    val accentColors = listOf(
        CustomColorOption(0xFF67D6E6L, "Soul Cyan", 0),
        CustomColorOption(0xFFFF7A2FL, "Ember Orange", 0),
        CustomColorOption(0xFF6CD4A5L, "Clover Mint", 0),
        CustomColorOption(0xFFA78BFAL, "Lilac Pop", 0),
        CustomColorOption(0xFFFF88AEL, "Sakura Pink", 90),
        CustomColorOption(0xFFFFD354L, "Crown Gold", 120)
    )

    val eyeColors = listOf(
        CustomColorOption(0xFF67D6E6L, "Cyan", 0),
        CustomColorOption(0xFF141722L, "Obsidian", 0),
        CustomColorOption(0xFFFF88AEL, "Sakura", 0),
        CustomColorOption(0xFF47B385L, "Emerald", 0),
        CustomColorOption(0xFFFFC95CL, "Amber", 0),
        CustomColorOption(0xFF8B5CF6L, "Violet", 0),
        CustomColorOption(0xFFE84F82L, "Ruby", 0)
    )

    val outlineColors = listOf(
        CustomColorOption(0xFF141722L, "Ink Black", 0),
        CustomColorOption(0xFF3E2D26L, "Cocoa Ink", 0),
        CustomColorOption(0xFF283A5AL, "Navy Ink", 0),
        CustomColorOption(0xFF4A2545L, "Plum Ink", 0),
        CustomColorOption(0xFF1F4D3FL, "Pine Ink", 0),
        CustomColorOption(0xFF5A5D72L, "Soft Slate", 0)
    )

    val doodlePalette = listOf(
        0xFF141722L,
        0xFFFFFFFFL,
        0xFFFF7A2FL,
        0xFFE84F82L,
        0xFFFF88AEL,
        0xFFFFD354L,
        0xFF47B385L,
        0xFF2B9EB3L,
        0xFF4A90D9L,
        0xFF8B5CF6L,
        0xFFA06B48L,
        0xFF94A3B8L
    )
}

enum class CoinPack(
    val key: String,
    val title: String,
    val coins: Int,
    val priceUsd: Double,
    val badge: String
) {
    POUCH_250("coins_250", "Starter Coin Pouch", 250, 0.99, "STARTER"),
    STACK_750("coins_750", "Focus Coin Stack", 750, 2.49, "POPULAR +25%"),
    CHEST_2000("coins_2000", "Grand Lastic Chest", 2000, 4.99, "BEST VALUE");

    val priceLabel: String get() = "$${"%.2f".format(priceUsd)}"
}

/**
 * Compact vector stroke stored in normalized 0f..1f mascot coordinates
 * so user doodles scale cleanly at every mascot size and animate with hops/bobbing.
 */
data class MascotDoodleStroke(
    val colorHex: Long = 0xFF141722L,
    val widthNorm: Float = 0.032f,
    val points: List<Pair<Float, Float>> = emptyList()
) {
    fun encode(): String {
        val color = (colorHex and 0xFFFFFFFFL).toString(16)
        val wInt = (widthNorm.coerceIn(0.008f, 0.12f) * 1000f).toInt()
        val pts = points.take(MAX_POINTS_PER_STROKE).joinToString(",") { (x, y) ->
            val xi = (x.coerceIn(0f, 1f) * 999f).toInt()
            val yi = (y.coerceIn(0f, 1f) * 999f).toInt()
            "$xi.$yi"
        }
        return "$color:$wInt:$pts"
    }

    companion object {
        const val MAX_STROKES = 64
        const val MAX_POINTS_PER_STROKE = 64

        fun decode(raw: String): MascotDoodleStroke? {
            if (raw.isBlank()) return null
            val parts = raw.split(":")
            if (parts.size < 3) return null
            val color = parts[0].toLongOrNull(16)?.let { it or 0xFF000000L } ?: 0xFF141722L
            val wNorm = ((parts[1].toIntOrNull() ?: 32) / 1000f).coerceIn(0.008f, 0.12f)
            val pts = parts[2].split(",").mapNotNull { token ->
                val xy = token.split(".")
                if (xy.size != 2) return@mapNotNull null
                val x = (xy[0].toIntOrNull() ?: return@mapNotNull null) / 999f
                val y = (xy[1].toIntOrNull() ?: return@mapNotNull null) / 999f
                x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f)
            }
            if (pts.isEmpty()) return null
            return MascotDoodleStroke(colorHex = color, widthNorm = wNorm, points = pts)
        }
    }
}

data class CustomMascotSpec(
    val name: String = "My Companion",
    val baseShape: CustomBaseShape = CustomBaseShape.HOLLOW_BUG,
    val shellColorHex: Long = 0xFFF7F7FAL,
    val cloakColorHex: Long = 0xFF2E354CL,
    val accentColorHex: Long = 0xFF67D6E6L,
    val eyeStyle: CustomEyeStyle = CustomEyeStyle.HOLLOW_VOID,
    val accessory: CustomAccessory = CustomAccessory.VESSEL_HORNS,
    val mouthStyle: CustomMouthStyle = CustomMouthStyle.AUTO_MOOD,
    val blushStyle: CustomBlushStyle = CustomBlushStyle.SOFT_OVAL,
    val outfitStyle: CustomOutfitStyle = CustomOutfitStyle.COZY_CLOAK,
    val auraStyle: CustomAuraStyle = CustomAuraStyle.NONE,
    val faceGear: CustomFaceGear = CustomFaceGear.NONE,
    val eyeColorHex: Long = 0xFF67D6E6L,
    val outlineColorHex: Long = 0xFF141722L,
    val doodleOnly: Boolean = false,
    val doodleStrokes: List<MascotDoodleStroke> = emptyList()
) {
    val hasDoodle: Boolean get() = doodleStrokes.isNotEmpty()

    fun encode(): String {
        val safeName = name
            .replace("|", " ")
            .replace(";", " ")
            .trim()
            .ifBlank { "My Companion" }
            .take(24)
        val encodedDoodle = doodleStrokes
            .takeLast(MascotDoodleStroke.MAX_STROKES)
            .joinToString(";") { it.encode() }
        return listOf(
            safeName,
            baseShape.key,
            (shellColorHex or 0xFF000000L).toString(16),
            (cloakColorHex or 0xFF000000L).toString(16),
            (accentColorHex or 0xFF000000L).toString(16),
            eyeStyle.key,
            accessory.key,
            mouthStyle.key,
            blushStyle.key,
            outfitStyle.key,
            auraStyle.key,
            faceGear.key,
            (eyeColorHex or 0xFF000000L).toString(16),
            (outlineColorHex or 0xFF000000L).toString(16),
            if (doodleOnly) "1" else "0",
            encodedDoodle
        ).joinToString("|")
    }

    companion object {
        fun decode(raw: String?): CustomMascotSpec {
            if (raw.isNullOrBlank()) return CustomMascotSpec()
            val parts = raw.split("|")
            if (parts.size < 7) return CustomMascotSpec()
            val strokes = if (parts.size >= 16 && parts[15].isNotBlank()) {
                parts[15].split(";").mapNotNull { MascotDoodleStroke.decode(it) }
                    .takeLast(MascotDoodleStroke.MAX_STROKES)
            } else {
                emptyList()
            }
            return CustomMascotSpec(
                name = parts[0].ifBlank { "My Companion" },
                baseShape = CustomBaseShape.fromKey(parts[1]),
                shellColorHex = (parts[2].toLongOrNull(16) ?: 0xFFF7F7FAL) or 0xFF000000L,
                cloakColorHex = (parts[3].toLongOrNull(16) ?: 0xFF2E354CL) or 0xFF000000L,
                accentColorHex = (parts[4].toLongOrNull(16) ?: 0xFF67D6E6L) or 0xFF000000L,
                eyeStyle = CustomEyeStyle.fromKey(parts[5]),
                accessory = CustomAccessory.fromKey(parts[6]),
                mouthStyle = if (parts.size > 7) CustomMouthStyle.fromKey(parts[7]) else CustomMouthStyle.AUTO_MOOD,
                blushStyle = if (parts.size > 8) CustomBlushStyle.fromKey(parts[8]) else CustomBlushStyle.SOFT_OVAL,
                outfitStyle = if (parts.size > 9) CustomOutfitStyle.fromKey(parts[9]) else CustomOutfitStyle.COZY_CLOAK,
                auraStyle = if (parts.size > 10) CustomAuraStyle.fromKey(parts[10]) else CustomAuraStyle.NONE,
                faceGear = if (parts.size > 11) CustomFaceGear.fromKey(parts[11]) else CustomFaceGear.NONE,
                eyeColorHex = if (parts.size > 12) (parts[12].toLongOrNull(16) ?: 0xFF67D6E6L) or 0xFF000000L else (parts[4].toLongOrNull(16) ?: 0xFF67D6E6L) or 0xFF000000L,
                outlineColorHex = if (parts.size > 13) (parts[13].toLongOrNull(16) ?: 0xFF141722L) or 0xFF000000L else 0xFF141722L,
                doodleOnly = parts.size > 14 && parts[14] == "1",
                doodleStrokes = strokes
            )
        }
    }
}

enum class AppThemeStyle(
    val key: String,
    val title: String,
    val subtitle: String,
    val priceUsd: Double,
    val isDark: Boolean,
    val unlockTier: UnlockTier = if (priceUsd <= 0.0) UnlockTier.FREE else UnlockTier.COINS_OR_ADS
) {
    HOLLOW_HALLOWNEST(
        key = "hollow_pale",
        title = "Bone Pale",
        subtitle = "Bone-white stickers, slate ink & soul cyan glow",
        priceUsd = 0.0,
        isDark = false,
        unlockTier = UnlockTier.FREE
    ),
    INK_EMBER(
        key = "ink_ember",
        title = "Ink & Ember",
        subtitle = "Classic crisp white & warm flame orange",
        priceUsd = 0.0,
        isDark = false,
        unlockTier = UnlockTier.FREE
    ),
    PAPER_MINT(
        key = "paper_mint",
        title = "Paper Mint",
        subtitle = "Soft off-white paper & fresh sage mint",
        priceUsd = 0.99,
        isDark = false,
        unlockTier = UnlockTier.COINS_OR_ADS
    ),
    MIKU_CYAN(
        key = "miku_cyan",
        title = "Idol Cyan",
        subtitle = "Cool frost cards, deep teal ink & electric cyan",
        priceUsd = 1.49,
        isDark = false,
        unlockTier = UnlockTier.COINS_OR_ADS
    ),
    SAKURA_CREAM(
        key = "sakura_cream",
        title = "Sakura Pastry",
        subtitle = "Warm vanilla cream, cocoa ink & strawberry rose",
        priceUsd = 1.49,
        isDark = false,
        unlockTier = UnlockTier.COINS_OR_ADS
    ),
    HORNET_SILK(
        key = "hornet_silk",
        title = "Crimson Silk",
        subtitle = "Crisp parchment cards & deep crimson silk accents",
        priceUsd = 1.99,
        isDark = false,
        unlockTier = UnlockTier.PAID_ONLY
    ),
    CYBER_ARCADE(
        key = "cyber_arcade",
        title = "Neon Arcade",
        subtitle = "Dark rhythm stage with neon violet & gold accents",
        priceUsd = 1.99,
        isDark = true,
        unlockTier = UnlockTier.PAID_ONLY
    ),
    MIDNIGHT_KNIGHT(
        key = "midnight_knight",
        title = "Midnight Knight",
        subtitle = "Deep cavern dark theme with bone text & cyan glow",
        priceUsd = 1.99,
        isDark = true,
        unlockTier = UnlockTier.PAID_ONLY
    ),
    CUSTOM_THEME(
        key = "custom_theme",
        title = "Custom Theme Studio",
        subtitle = "Mix your own background base & accent colors (Free studio!)",
        priceUsd = 0.0,
        isDark = false,
        unlockTier = UnlockTier.FREE
    );

    val isFree: Boolean get() = unlockTier == UnlockTier.FREE
    val isPaidOnly: Boolean get() = unlockTier == UnlockTier.PAID_ONLY
    val priceLabel: String get() = if (isFree) "FREE" else "$${"%.2f".format(priceUsd)}"
    val coinPrice: Int
        get() = when {
            isFree || isPaidOnly -> 0
            priceUsd >= 1.4 -> 420
            else -> 280
        }
    val adsRequired: Int
        get() = if (unlockTier == UnlockTier.COINS_OR_ADS) 10 else 0

    companion object {
        fun fromKey(key: String?): AppThemeStyle =
            entries.firstOrNull { it.key == key } ?: HOLLOW_HALLOWNEST
    }
}

enum class CustomThemeBase(val key: String, val label: String, val coinPrice: Int = 0, val isDark: Boolean = false) {
    CRISP_WHITE("crisp_white", "Crisp White", 0, false),
    WARM_CREAM("warm_cream", "Warm Cream", 0, false),
    MINT_PAPER("mint_paper", "Mint Paper", 80, false),
    LAVENDER_MIST("lavender_mist", "Lavender Mist", 110, false),
    OBSIDIAN_NIGHT("obsidian_night", "Obsidian Dark", 150, true);

    val isFree: Boolean get() = coinPrice <= 0
    val partKey: String get() = "tbase:$key"

    companion object {
        fun fromKey(key: String?): CustomThemeBase = entries.firstOrNull { it.key == key } ?: CRISP_WHITE
    }
}

object CustomThemeCatalog {
    val accentOptions = listOf(
        CustomColorOption(0xFF2B9EB3L, "Soul Cyan", 0),
        CustomColorOption(0xFFFF7A2FL, "Ember Orange", 0),
        CustomColorOption(0xFF21A163L, "Matcha Green", 80),
        CustomColorOption(0xFFE3567DL, "Sakura Rose", 100),
        CustomColorOption(0xFF8B5CF6L, "Arcade Violet", 120),
        CustomColorOption(0xFFE0A800L, "Royal Gold", 140)
    )
}

data class CustomThemeSpec(
    val base: CustomThemeBase = CustomThemeBase.CRISP_WHITE,
    val accentHex: Long = 0xFF2B9EB3L
) {
    fun encode(): String = "${base.key}|${accentHex.toString(16)}"

    companion object {
        fun decode(raw: String?): CustomThemeSpec {
            if (raw.isNullOrBlank()) return CustomThemeSpec()
            val parts = raw.split("|")
            if (parts.size < 2) return CustomThemeSpec()
            return CustomThemeSpec(
                base = CustomThemeBase.fromKey(parts[0]),
                accentHex = parts[1].toLongOrNull(16) ?: 0xFF2B9EB3L
            )
        }
    }
}

enum class AppLogoStyle(
    val key: String,
    val title: String,
    val subtitle: String,
    val priceUsd: Double,
    val launcherLabel: String = "Lastic",
    val unlockTier: UnlockTier = if (priceUsd <= 0.0) UnlockTier.FREE else UnlockTier.COINS_OR_ADS
) {
    HOLLOW_CREST(
        key = "hollow_crest",
        title = "Lumen Crest",
        subtitle = "Matte beetle crest with glowing antennae",
        priceUsd = 0.0,
        launcherLabel = "Lastic",
        unlockTier = UnlockTier.FREE
    ),
    CUTE_PAW(
        key = "cute_paw",
        title = "Mochi Paw",
        subtitle = "Soft rounded kitty paw emblem",
        priceUsd = 0.0,
        launcherLabel = "Mochi Paw",
        unlockTier = UnlockTier.FREE
    ),
    CALCULATOR_STEALTH(
        key = "calculator",
        title = "Calculator Vault",
        subtitle = "Stealthy minimal calculator crest & app name",
        priceUsd = 0.0,
        launcherLabel = "Calculator",
        unlockTier = UnlockTier.FREE
    ),
    CYAN_NOTE(
        key = "cyan_note",
        title = "Idol Beat",
        subtitle = "Mint music note & twin-tail charm",
        priceUsd = 0.99,
        launcherLabel = "Idol Beat",
        unlockTier = UnlockTier.COINS_OR_ADS
    ),
    SAKURA_RIBBON(
        key = "sakura_ribbon",
        title = "Sakura Blossom",
        subtitle = "Five-petal flower & sweet ribbon",
        priceUsd = 0.99,
        launcherLabel = "Sakura",
        unlockTier = UnlockTier.COINS_OR_ADS
    ),
    STEALTH_NOTES(
        key = "stealth_notes",
        title = "Focus Notes",
        subtitle = "Discreet study notebook icon & app name",
        priceUsd = 0.99,
        launcherLabel = "Focus Notes",
        unlockTier = UnlockTier.COINS_OR_ADS
    ),
    KNIGHT_SEAL(
        key = "knight_seal",
        title = "Soul Lantern",
        subtitle = "Glowing pale cyan void charm",
        priceUsd = 1.49,
        launcherLabel = "Soul Lantern",
        unlockTier = UnlockTier.PAID_ONLY
    ),
    HORNET_MASK(
        key = "hornet_mask",
        title = "Crimson Silk Crest",
        subtitle = "Pointed silk mask crest with ruby glow",
        priceUsd = 1.49,
        launcherLabel = "Crimson Silk",
        unlockTier = UnlockTier.PAID_ONLY
    ),
    CUSTOM_LOGO(
        key = "custom_logo",
        title = "Custom Logo Studio",
        subtitle = "Design your own crest shape & colors (Free studio!)",
        priceUsd = 0.0,
        launcherLabel = "My Crest",
        unlockTier = UnlockTier.FREE
    ),
    CUSTOM_GALLERY_LOGO(
        key = "custom_gallery",
        title = "Gallery Photo Logo",
        subtitle = "Upload any photo from your gallery for your app crest & shortcut",
        priceUsd = 1.99,
        launcherLabel = "Photo Crest",
        unlockTier = UnlockTier.PAID_ONLY
    );

    val isFree: Boolean get() = unlockTier == UnlockTier.FREE
    val isPaidOnly: Boolean get() = unlockTier == UnlockTier.PAID_ONLY
    val priceLabel: String get() = if (isFree) "FREE" else "$${"%.2f".format(priceUsd)}"
    val coinPrice: Int
        get() = when {
            isFree || isPaidOnly -> 0
            priceUsd >= 1.4 -> 360
            else -> 300
        }
    val adsRequired: Int
        get() = if (unlockTier == UnlockTier.COINS_OR_ADS) 10 else 0

    companion object {
        fun fromKey(key: String?): AppLogoStyle =
            entries.firstOrNull { it.key == key } ?: HOLLOW_CREST
    }
}

enum class CustomLogoEmblem(val key: String, val label: String, val coinPrice: Int = 0) {
    GEM("gem", "Crystal", 0),
    STAR("star", "Star", 0),
    HEART("heart", "Heart", 80),
    BOLT("bolt", "Spark", 110),
    CROWN("crown", "Crown", 150);

    val isFree: Boolean get() = coinPrice <= 0
    val partKey: String get() = "lemb:$key"

    companion object {
        fun fromKey(key: String?): CustomLogoEmblem = entries.firstOrNull { it.key == key } ?: GEM
    }
}

object CustomLogoCatalog {
    val bgColors = listOf(
        CustomColorOption(0xFF171B29L, "Midnight Slate", 0),
        CustomColorOption(0xFFFFF5F7L, "Blush White", 0),
        CustomColorOption(0xFF132F38L, "Idol Teal", 90),
        CustomColorOption(0xFF3E1828L, "Crimson Silk", 110),
        CustomColorOption(0xFF281C42L, "Arcade Indigo", 130)
    )
    val iconColors = listOf(
        CustomColorOption(0xFF67D6E6L, "Soul Cyan", 0),
        CustomColorOption(0xFFFF7A2FL, "Ember Orange", 0),
        CustomColorOption(0xFFFF88AEL, "Sakura Pink", 80),
        CustomColorOption(0xFFFFD354L, "Crown Gold", 110),
        CustomColorOption(0xFF6CD4A5L, "Mint Glow", 100)
    )
}

data class CustomLogoSpec(
    val emblem: CustomLogoEmblem = CustomLogoEmblem.GEM,
    val bgHex: Long = 0xFF171B29L,
    val iconHex: Long = 0xFF67D6E6L
) {
    fun encode(): String = "${emblem.key}|${bgHex.toString(16)}|${iconHex.toString(16)}"

    companion object {
        fun decode(raw: String?): CustomLogoSpec {
            if (raw.isNullOrBlank()) return CustomLogoSpec()
            val parts = raw.split("|")
            if (parts.size < 3) return CustomLogoSpec()
            return CustomLogoSpec(
                emblem = CustomLogoEmblem.fromKey(parts[0]),
                bgHex = parts[1].toLongOrNull(16) ?: 0xFF171B29L,
                iconHex = parts[2].toLongOrNull(16) ?: 0xFF67D6E6L
            )
        }
    }
}
