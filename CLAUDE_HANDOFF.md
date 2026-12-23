# Lastic — Claude Handoff Guide

## Overview
**Lastic** is an Android self-control companion built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. It combines streak tracking, an honesty engine, protection alerts/overlays, collectible companion mascots, themes, and focus arcade mini-games.

> **Export Tip:** Always edit this source project (ZIP or GitHub). Do **not** try to edit a compiled `.apk` in Claude—an APK is a packaged binary meant only for installing on an Android phone.

## How to Build & Test
- **Build debug APK:** `./gradlew :app:assembleDebug`
- **Run core unit tests:** `./gradlew :app:testDebugUnitTest --tests "com.example.HonestyEngineTest" --tests "com.example.ExampleUnitTest"`
- **Do not** run `./gradlew clean` unless necessary, and **do not** modify `debug.keystore`, `debug.keystore.base64`, `signingConfigs`, or `buildTypes` signing assignments in `app/build.gradle.kts`.
- Keep secrets/API keys out of source code and `metadata.json`.

## Active Mascot Roster
Only the following companions are active in `app/src/main/java/com/example/data/model/CustomizationModels.kt`:
- **Classic (Hollow Knight originals):** `HOLLOW_BUG`, `BABY_HORNET`
- **Anime Girls (user-provided portraits in `app/src/main/res/drawable/`):**
  - `MIKU_IDOL` (`photo_idol_miku.jpg`)
  - `TETO_DRILL` (`photo_idol_teto.jpg`)
  - `WAGURI_SWEET` (`photo_idol_waguri.jpg`)
  - `REM_MAID` (`photo_idol_rem.jpg`)
  - `BEAKO_LIBRARY` (`photo_idol_beako.jpg`)
- **Studio / Upload slots:** `CUSTOM_MASCOT`, `GALLERY_MASCOT`

`MascotStyle.fromKey(key)` safely falls back to `HOLLOW_BUG` for any removed legacy mascot key.

## Key Modules (`app/src/main/java/com/example/`)
- **`data/model/`**
  - `CustomizationModels.kt` — Mascots, unlock tiers, custom studio parts, themes, logos, coin packs.
  - `EmberModels.kt` — App domain models and sound packs.
- **`data/engine/`**
  - `MascotPersonality.kt` — Per-mascot dialogue, reactions, and `topStreakReminder(streakDays)` tsundere copy.
  - `HonestyEngine.kt` — Streak, honesty checks, and urge/content helpers.
- **`data/local/` & `data/repo/`** — Local preferences (including cached `streakDays` for background overlays) and data repositories.
- **`protection/`**
  - `EmberBlockerAccessibilityService.kt` — Detects blocked/adult browsing and displays the top streak-loss reminder overlay using the active mascot.
  - `EmberOverlayBlocker.kt` — Floating top reminder and blocking overlay helpers.
  - `ProtectionMonitor.kt` — Protection monitoring state.
  - `StopAlertNotifier.kt` — Notification alerts including current streak days.
- **`ui/components/`**
  - `LasticArtwork.kt` — Mascot rendering, portraits, custom mascot canvas drawing, and talking bounce + squash-and-stretch animation (`talking: Boolean`).
  - `StickerComponents.kt` — Shared sticker-style buttons, cards, badges, and speech rows.
  - `RewardedAdDialog.kt` — Rewarded ad modal UI.
- **`ui/screens/`**
  - `HomeAndUrgeScreens.kt` — Home dashboard and Urge Mode screens.
  - `ProtectionAndCheckInScreens.kt` — Protection alerts, Lag Mode, Video Warning, Still Watching, and check-ins (with pinned `TsundereStreakReminderBanner`).
  - `CustomizeShopScreen.kt` — Mascot/Theme/Logo shop and Custom Studio (`All`, `Classic`, `Anime Girls` filters).
  - `ArcadeGamesScreen.kt` — Arcade hub plus Neon Blitz, Color Stroop, Schulte Speed Grid, and Memory Pair Dash.
  - `RhythmAndDashGames.kt` — Rhythm Rush with closest-note tap matching, progress bar, and hit/empty-tap feedback.
  - `ChessAndBlockGames.kt` — Block Puzzle with edge-snapping placement, line-clear flashes, piece dimensions, and unplaceable indicators.
  - `WordleGame.kt` — Focus Wordle with wrapped hints and full-width `48.dp`-tall keyboard keys.
  - `CaloriesBuddySettingsScreens.kt` — Settings, photo credits, and companion utilities.
  - `OnboardingScreens.kt`, `QuestsRanksStatsScreens.kt` — Onboarding, quests, ranks, and stats.
- **`audio/` & `auth/`** — Sound effects engine and authentication helpers.
- **`ui/state/` & `ui/theme/`** — App state/ViewModel and Material 3 palette/typography/theme.

## Important Conventions
- Keep all interactive touch targets at least `48.dp` (`minimumInteractiveComponentSize()` on compact custom chips/pills).
- Respect accessibility reduce-motion settings when modifying animations.
- Use `.dp` / `.sp` sizing in Compose and Canvas (avoid hardcoded raw pixel sizes).
- Kotlin package-level `private data class` names still collide across files in the same package (e.g. `com.example.ui.screens`)—give helper classes unique names.
- Keep `app_name` in `app/src/main/res/values/strings.xml` in sync with `name` in `metadata.json`.

## Recent Verified State
- Unused mascots and their 7 JPG drawables were removed cleanly.
- All arcade mini-games were audited and fixed.
- Both `:app:compileDebugKotlin` and the `HonestyEngineTest` / `ExampleUnitTest` suites pass cleanly.
