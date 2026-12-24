package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.example.data.model.AppLogoStyle

/**
 * Switches the real Android home-screen launcher icon and app name by toggling
 * the matching `<activity-alias>` entries declared in `AndroidManifest.xml`.
 */
object AppIconManager {
    private const val TAG = "AppIconManager"

    private val aliasSuffixByStyle: Map<AppLogoStyle, String> = mapOf(
        AppLogoStyle.HOLLOW_CREST to "com.example.MainActivityHollowCrest",
        AppLogoStyle.CUTE_PAW to "com.example.MainActivityPaw",
        AppLogoStyle.CALCULATOR_STEALTH to "com.example.MainActivityCalc",
        AppLogoStyle.CYAN_NOTE to "com.example.MainActivityNote",
        AppLogoStyle.SAKURA_RIBBON to "com.example.MainActivitySakura",
        AppLogoStyle.STEALTH_NOTES to "com.example.MainActivityNeutral",
        AppLogoStyle.KNIGHT_SEAL to "com.example.MainActivityLantern",
        AppLogoStyle.HORNET_MASK to "com.example.MainActivityCrimson",
        AppLogoStyle.CUSTOM_LOGO to "com.example.MainActivityCustom",
        AppLogoStyle.CUSTOM_GALLERY_LOGO to "com.example.MainActivityGallery"
    )

    fun resolveEffectiveLogo(selectedLogo: AppLogoStyle, neutralStealthEnabled: Boolean): AppLogoStyle {
        return if (neutralStealthEnabled &&
            selectedLogo != AppLogoStyle.CALCULATOR_STEALTH &&
            selectedLogo != AppLogoStyle.STEALTH_NOTES
        ) {
            AppLogoStyle.STEALTH_NOTES
        } else {
            selectedLogo
        }
    }

    /**
     * Enables the alias for [effectiveLogo] FIRST, then disables all other aliases
     * using `DONT_KILL_APP`. No-ops safely if the desired alias is already the sole active one.
     */
    fun applyLogo(
        context: Context,
        selectedLogo: AppLogoStyle,
        neutralStealthEnabled: Boolean
    ): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val targetStyle = resolveEffectiveLogo(selectedLogo, neutralStealthEnabled)
        val targetClass = aliasSuffixByStyle[targetStyle] ?: return false

        return runCatching {
            val allAliases = aliasSuffixByStyle.values.map { ComponentName(appContext, it) }
            val targetComponent = ComponentName(appContext, targetClass)

            val targetAlreadyEnabled = isComponentEnabled(pm, targetComponent)
            val othersToDisable = allAliases.filter { it != targetComponent && isComponentEnabled(pm, it) }

            if (targetAlreadyEnabled && othersToDisable.isEmpty()) {
                return@runCatching false
            }

            // Enable target FIRST so the launcher never sees zero enabled launcher icons
            if (!targetAlreadyEnabled) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            othersToDisable.forEach { alias ->
                pm.setComponentEnabledSetting(
                    alias,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed to switch launcher icon to $targetClass", err)
        }.getOrDefault(false)
    }

    private fun isComponentEnabled(pm: PackageManager, component: ComponentName): Boolean {
        return when (pm.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            else -> component.className == aliasSuffixByStyle[AppLogoStyle.HOLLOW_CREST]
        }
    }
}
