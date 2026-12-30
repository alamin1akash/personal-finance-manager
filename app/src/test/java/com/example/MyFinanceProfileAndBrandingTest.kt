package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.AppIconBrandingManager
import com.example.ui.theme.AppIconBrandingStore
import com.example.ui.theme.AppIconPreset
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.DynamicThemeStore
import com.example.ui.theme.ThemeAccent
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage
import com.example.util.ThemePreferenceManager
import com.example.util.UserProfileManager
import com.example.util.UserProfileStore
import com.example.util.UserRoleBadge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyFinanceProfileAndBrandingTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun perUserThemePreferencesAreStrictlyIsolatedAndSurviveGlobalLock() {
        val store = DynamicThemeStore(context)
        val manager = ThemeStudioManager(store)
        manager.resetAllToDefault()

        // User A selects Water Glass + Blue
        manager.switchUser("user_a")
        assertTrue(
            manager.applyUserTheme(
                ThemeConfig(accent = ThemeAccent.BLUE, cardStyle = CardMaterialStyle.WATER_GLASS)
            )
        )
        manager.setAccountCardStyle(10L, CardMaterialStyle.FLOWER)

        // User B selects Metallic + Purple
        manager.switchUser("user_b")
        assertTrue(
            manager.applyUserTheme(
                ThemeConfig(accent = ThemeAccent.PURPLE, cardStyle = CardMaterialStyle.METALLIC)
            )
        )
        assertNull(manager.userPrefs.value.accountCardStyles[10L])

        // Admin enables Global Theme Lock
        manager.setAdminDefaultTheme(ThemeConfig(cardStyle = CardMaterialStyle.LINEN))
        manager.setGlobalThemeLock(true)
        assertEquals(CardMaterialStyle.LINEN, manager.resolvedTheme.value.effectiveCardStyle)

        // Unlock restores User B's theme
        manager.setGlobalThemeLock(false)
        assertEquals(CardMaterialStyle.METALLIC, manager.resolvedTheme.value.effectiveCardStyle)
        assertEquals(ThemeAccent.PURPLE, manager.resolvedTheme.value.config.accent)

        // Switching back to User A restores User A's theme & card style
        manager.switchUser("user_a")
        assertEquals(CardMaterialStyle.WATER_GLASS, manager.resolvedTheme.value.effectiveCardStyle)
        assertEquals(ThemeAccent.BLUE, manager.resolvedTheme.value.config.accent)
        assertEquals(CardMaterialStyle.FLOWER, manager.resolveForAccount(10L).effectiveCardStyle)
    }

    @Test
    fun userProfileStoreIsolatesAndPersistsProfilesPerUser() {
        val manager = UserProfileManager(UserProfileStore(context))

        manager.switchUser("alice_1", role = UserRoleBadge.FAMILY, emailHint = "alice@example.com")
        manager.updateProfile(
            fullName = "Alice Rahman",
            username = "alice_r",
            email = "alice@example.com",
            phone = "+8801700000001"
        )

        manager.switchUser("bob_2", role = UserRoleBadge.ADMIN, emailHint = "bob@example.com")
        manager.updateProfile(
            fullName = "Bob Karim",
            username = "bob_admin",
            email = "bob@example.com",
            phone = "+8801800000002"
        )

        // Reload fresh manager instance simulating logout/relaunch
        val reloaded = UserProfileManager(UserProfileStore(context))
        reloaded.switchUser("alice_1", role = UserRoleBadge.FAMILY)
        assertEquals("Alice Rahman", reloaded.profile.value.fullName)
        assertEquals("AR", reloaded.profile.value.initials)
        assertEquals("alice_r", reloaded.profile.value.username)
        assertEquals(UserRoleBadge.FAMILY, reloaded.profile.value.role)

        reloaded.switchUser("bob_2", role = UserRoleBadge.ADMIN)
        assertEquals("Bob Karim", reloaded.profile.value.fullName)
        assertEquals("BK", reloaded.profile.value.initials)
        assertEquals(UserRoleBadge.ADMIN, reloaded.profile.value.role)
    }

    @Test
    fun perUserLanguagePersistsIndependently() {
        ThemePreferenceManager.setLanguage(context, AppLanguage.BN, "user_bn")
        ThemePreferenceManager.setLanguage(context, AppLanguage.EN, "user_en")

        assertEquals(AppLanguage.BN, ThemePreferenceManager.getLanguage(context, "user_bn"))
        assertEquals(AppLanguage.EN, ThemePreferenceManager.getLanguage(context, "user_en"))
    }

    @Test
    fun appIconBrandingManagerPersistsPresetAndResetsToDefault() {
        val manager = AppIconBrandingManager(AppIconBrandingStore(context))
        manager.saveIconPreset(AppIconPreset.LUXURY_GOLD)

        val reloaded = AppIconBrandingManager(AppIconBrandingStore(context))
        assertEquals(AppIconPreset.LUXURY_GOLD, reloaded.config.value.preset)

        reloaded.saveIconPreset(AppIconPreset.ROYAL_VIOLET)
        assertEquals(AppIconPreset.ROYAL_VIOLET, reloaded.config.value.preset)

        reloaded.resetToDefault()
        assertEquals(AppIconPreset.EMERALD_DEFAULT, reloaded.config.value.preset)
        assertNull(reloaded.config.value.customLogoPath)
    }

    @Test
    fun launchStateMachineRoutesSessionAndBiometricsCorrectly() {
        assertEquals(
            com.example.util.LaunchDestination.LOGIN,
            com.example.util.LaunchFlowController.resolveDestination(hasValidSession = false, biometricEnabled = false)
        )
        assertEquals(
            com.example.util.LaunchDestination.LOGIN,
            com.example.util.LaunchFlowController.resolveDestination(hasValidSession = false, biometricEnabled = true)
        )
        assertEquals(
            com.example.util.LaunchDestination.DASHBOARD,
            com.example.util.LaunchFlowController.resolveDestination(hasValidSession = true, biometricEnabled = false)
        )
        assertEquals(
            com.example.util.LaunchDestination.BIOMETRIC_LOCK,
            com.example.util.LaunchFlowController.resolveDestination(hasValidSession = true, biometricEnabled = true)
        )
    }

    @Test
    fun backgroundGraceTrackerRelocksOnlyAfterGracePeriod() {
        val tracker = com.example.util.BackgroundGraceTracker(gracePeriodMs = 30_000L)

        // Resume within 30s grace period does NOT relock
        tracker.onBackgrounded(nowMs = 100_000L)
        assertEquals(false, tracker.shouldRelockOnResume(nowMs = 120_000L, isLockConfigured = true))

        // Resume after >= 30s DOES relock
        tracker.onBackgrounded(nowMs = 200_000L)
        assertEquals(true, tracker.shouldRelockOnResume(nowMs = 231_000L, isLockConfigured = true))

        // Never relocks when app lock is disabled
        tracker.onBackgrounded(nowMs = 300_000L)
        assertEquals(false, tracker.shouldRelockOnResume(nowMs = 400_000L, isLockConfigured = false))
    }
}
