package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.AdminThemeMode
import com.example.ui.theme.AdminThemeSettings
import com.example.ui.theme.CardGradientPreset
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.DynamicThemeResolver
import com.example.ui.theme.DynamicThemeStore
import com.example.ui.theme.ThemeAccent
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.ThemeStudioManager
import com.example.ui.theme.UserThemePrefs
import com.example.util.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DynamicThemeStudioTest {

    private lateinit var store: DynamicThemeStore
    private lateinit var manager: ThemeStudioManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        store = DynamicThemeStore(context)
        manager = ThemeStudioManager(store)
        manager.resetAllToDefault()
    }

    @Test
    fun previewOverrideTakesHighestPriorityWithoutMutatingStoredPrefs() {
        val admin = AdminThemeSettings(
            mode = AdminThemeMode.DEFAULT_PLUS_PERSONAL,
            defaultTheme = ThemeConfig(cardStyle = CardMaterialStyle.GRADIENT)
        )
        val user = UserThemePrefs(
            personalTheme = ThemeConfig(cardStyle = CardMaterialStyle.LINEN, accent = ThemeAccent.PURPLE)
        )
        val preview = ThemeConfig(cardStyle = CardMaterialStyle.WATER_GLASS, accent = ThemeAccent.BLUE)

        val resolved = DynamicThemeResolver.resolveTheme(admin, user, previewOverride = preview)
        assertTrue(resolved.isPreviewActive)
        assertEquals(CardMaterialStyle.WATER_GLASS, resolved.effectiveCardStyle)
        assertEquals(ThemeAccent.BLUE, resolved.config.accent)
        // Stored prefs untouched
        assertEquals(CardMaterialStyle.LINEN, user.personalTheme?.cardStyle)
    }

    @Test
    fun globalThemeLockEnforcesDefaultAndPreservesUserPersonalThemeOnUnlock() {
        val personal = ThemeConfig(
            appMode = AppThemeMode.DARK,
            accent = ThemeAccent.PINK,
            cardStyle = CardMaterialStyle.FLOWER,
            gradientPreset = CardGradientPreset.PINK_CORAL,
            roundnessDp = 28f
        )
        assertTrue(manager.applyUserTheme(personal))
        manager.setAccountCardStyle(1L, CardMaterialStyle.WATER_GLASS)
        manager.setAccountCardStyle(2L, CardMaterialStyle.HOLOGRAPHIC)

        // Admin sets default and locks globally
        manager.setAdminDefaultTheme(ThemeConfig(cardStyle = CardMaterialStyle.METALLIC, accent = ThemeAccent.EMERALD))
        manager.setGlobalThemeLock(true)

        val lockedResolved = manager.resolvedTheme.value
        assertTrue(lockedResolved.isLockedByAdmin)
        assertEquals(CardMaterialStyle.METALLIC, lockedResolved.effectiveCardStyle)
        assertEquals(CardMaterialStyle.METALLIC, manager.resolveForAccount(1L).effectiveCardStyle)
        // Personal edits blocked during lock
        assertFalse(manager.applyUserTheme(ThemeConfig(cardStyle = CardMaterialStyle.CARBON_FIBER)))
        // Personal theme MUST remain preserved in storage
        assertEquals(CardMaterialStyle.FLOWER, manager.userPrefs.value.personalTheme?.cardStyle)
        assertEquals(CardMaterialStyle.WATER_GLASS, manager.userPrefs.value.accountCardStyles[1L])

        // Admin unlocks -> user's personal theme & per-account branding restore automatically!
        manager.setGlobalThemeLock(false)
        val restored = manager.resolvedTheme.value
        assertFalse(restored.isLockedByAdmin)
        assertEquals(CardMaterialStyle.FLOWER, restored.effectiveCardStyle)
        assertEquals(ThemeAccent.PINK, restored.config.accent)
        assertEquals(CardMaterialStyle.WATER_GLASS, manager.resolveForAccount(1L).effectiveCardStyle)
        assertEquals(CardMaterialStyle.HOLOGRAPHIC, manager.resolveForAccount(2L).effectiveCardStyle)
    }

    @Test
    fun selectiveAccessModeFallsBackForDisallowedStylesAndBlocksPerAccountOverrides() {
        val admin = AdminThemeSettings(
            mode = AdminThemeMode.SELECTIVE_ACCESS,
            defaultTheme = ThemeConfig(cardStyle = CardMaterialStyle.GRADIENT),
            availableThemes = setOf(CardMaterialStyle.GRADIENT, CardMaterialStyle.WATER_GLASS)
        )
        val user = UserThemePrefs(
            personalTheme = ThemeConfig(cardStyle = CardMaterialStyle.CARBON_FIBER),
            accountCardStyles = mapOf(
                10L to CardMaterialStyle.WATER_GLASS, // allowed
                20L to CardMaterialStyle.HOLOGRAPHIC  // disallowed
            )
        )

        val base = DynamicThemeResolver.resolveTheme(admin, user)
        assertEquals(CardMaterialStyle.GRADIENT, base.effectiveCardStyle)

        val acc10 = DynamicThemeResolver.resolveTheme(admin, user, accountId = 10L)
        assertEquals(CardMaterialStyle.WATER_GLASS, acc10.effectiveCardStyle)

        val acc20 = DynamicThemeResolver.resolveTheme(admin, user, accountId = 20L)
        assertEquals(CardMaterialStyle.GRADIENT, acc20.effectiveCardStyle)
        assertFalse(DynamicThemeResolver.isStyleSelectable(CardMaterialStyle.HOLOGRAPHIC, admin))
        assertTrue(DynamicThemeResolver.isStyleSelectable(CardMaterialStyle.WATER_GLASS, admin))
    }

    @Test
    fun userAndAdminPreferencesPersistAcrossNewManagerInstance() {
        manager.setFeaturedTheme(CardMaterialStyle.EMBOSSED_3D)
        manager.applyUserTheme(
            ThemeConfig(
                accent = ThemeAccent.ORANGE,
                cardStyle = CardMaterialStyle.EMBOSSED_3D,
                roundnessDp = 26f,
                shadowDp = 8f,
                fontScale = 1.08f
            )
        )
        manager.setAccountCardStyle(42L, CardMaterialStyle.NEUMORPHIC)

        // Simulate app restart / logout-login cycle with a fresh manager reading the same store
        val reloaded = ThemeStudioManager(store)
        assertEquals(CardMaterialStyle.EMBOSSED_3D, reloaded.adminSettings.value.featuredTheme)
        assertNotNull(reloaded.userPrefs.value.personalTheme)
        assertEquals(ThemeAccent.ORANGE, reloaded.resolvedTheme.value.config.accent)
        assertEquals(CardMaterialStyle.EMBOSSED_3D, reloaded.resolvedTheme.value.effectiveCardStyle)
        assertEquals(26f, reloaded.resolvedTheme.value.config.roundnessDp, 0.01f)
        assertEquals(1.08f, reloaded.resolvedTheme.value.config.fontScale, 0.01f)
        assertEquals(CardMaterialStyle.NEUMORPHIC, reloaded.resolveForAccount(42L).effectiveCardStyle)
    }

    @Test
    fun forceUpdateAllUsersLocksAndResetAllClearsCleanly() {
        manager.applyUserTheme(ThemeConfig(cardStyle = CardMaterialStyle.LINEN))
        manager.forceUpdateAllUsers()

        assertEquals(AdminThemeMode.FORCE_GLOBAL, manager.adminSettings.value.mode)
        assertTrue(manager.adminSettings.value.lockGlobal)
        assertEquals(CardMaterialStyle.LINEN, manager.userPrefs.value.personalTheme?.cardStyle) // still preserved!

        manager.resetAllToDefault()
        assertEquals(AdminThemeMode.DEFAULT_PLUS_PERSONAL, manager.adminSettings.value.mode)
        assertFalse(manager.adminSettings.value.lockGlobal)
        assertEquals(CardMaterialStyle.GRADIENT, manager.resolvedTheme.value.effectiveCardStyle)
    }
}
