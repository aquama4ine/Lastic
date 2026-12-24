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
    HOLLOW_BUG("bug", "Lumen Beetle"),
    ANIME_CHIBI("anime", "Anime Chibi"),
    FLOPPY_BUNNY("bunny", "Bunny"),
    CHUBBY_KITTY("kitty", "Kitty");

    companion object {
        fun fromKey(key: String?): CustomBaseShape =
            entries.firstOrNull { it.key == key } ?: HOLLOW_BUG
    }
}

enum class CustomEyeStyle(val key: String, val label: String) {
    HOLLOW_VOID("void", "Void Oval"),
    SPARKLE_ANIME("sparkle", "Anime Sparkle"),
    SLEEPY_COZY("cozy", "Cozy Curve"),
    STAR_EYES("star", "Starry");

    companion object {
        fun fromKey(key: String?): CustomEyeStyle =
            entries.firstOrNull { it.key == key } ?: HOLLOW_VOID
    }
}

enum class CustomAccessory(val key: String, val label: String, val coinPrice: Int = 0) {
    VESSEL_HORNS("horns", "Glow Antennae", 0),
    CAT_EARS("ears", "Kitty Ears", 0),
    FLOWER_SPROUT("sprout", "Clover Sprout", 0),
    BLACK_HEADBAND("headband", "Ribbon Band", 90),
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
        CustomColorOption(0xFF37C7C0L, "Idol Turquoise", 100),
        CustomColorOption(0xFF211B2EL, "Midnight Plum", 110),
        CustomColorOption(0xFFFFD885L, "Starlight Gold", 120)
    )

    val cloakColors = listOf(
        CustomColorOption(0xFF2E354CL, "Slate Indigo", 0),
        CustomColorOption(0xFF47B385L, "Matcha Sage", 0),
        CustomColorOption(0xFFF4F6FAL, "Frost White", 0),
        CustomColorOption(0xFFE84F82L, "Crimson Silk", 100),
        CustomColorOption(0xFF171923L, "Obsidian Void", 110),
        CustomColorOption(0xFF7B5EA7L, "Royal Violet", 130)
    )

    val accentColors = listOf(
        CustomColorOption(0xFF67D6E6L, "Soul Cyan", 0),
        CustomColorOption(0xFFFF7A2FL, "Ember Orange", 0),
        CustomColorOption(0xFF6CD4A5L, "Clover Mint", 0),
        CustomColorOption(0xFFFF88AEL, "Sakura Pink", 90),
        CustomColorOption(0xFFFFD354L, "Crown Gold", 120)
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

data class CustomMascotSpec(
    val name: String = "My Companion",
    val baseShape: CustomBaseShape = CustomBaseShape.HOLLOW_BUG,
    val shellColorHex: Long = 0xFFF7F7FAL,
    val cloakColorHex: Long = 0xFF2E354CL,
    val accentColorHex: Long = 0xFF67D6E6L,
    val eyeStyle: CustomEyeStyle = CustomEyeStyle.HOLLOW_VOID,
    val accessory: CustomAccessory = CustomAccessory.VESSEL_HORNS
) {
    fun encode(): String {
        val safeName = name.replace("|", " ").trim().ifBlank { "My Companion" }.take(24)
        return listOf(
            safeName,
            baseShape.key,
            shellColorHex.toString(16),
            cloakColorHex.toString(16),
            accentColorHex.toString(16),
            eyeStyle.key,
            accessory.key
        ).joinToString("|")
    }

    companion object {
        fun decode(raw: String?): CustomMascotSpec {
            if (raw.isNullOrBlank()) return CustomMascotSpec()
            val parts = raw.split("|")
            if (parts.size < 7) return CustomMascotSpec()
            return CustomMascotSpec(
                name = parts[0].ifBlank { "My Companion" },
                baseShape = CustomBaseShape.fromKey(parts[1]),
                shellColorHex = parts[2].toLongOrNull(16) ?: 0xFFF7F7FAL,
                cloakColorHex = parts[3].toLongOrNull(16) ?: 0xFF2E354CL,
                accentColorHex = parts[4].toLongOrNull(16) ?: 0xFF67D6E6L,
                eyeStyle = CustomEyeStyle.fromKey(parts[5]),
                accessory = CustomAccessory.fromKey(parts[6])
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
