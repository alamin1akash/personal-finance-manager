package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.AppAccessRole
import com.example.security.CredentialSecurityHelper
import com.example.util.ApkInstallEvent
import com.example.util.ApkPreflightIssue
import com.example.util.AppLanguage
import com.example.util.AppUpdateChecker
import com.example.util.RoleAccessPolicy
import com.example.util.Strings
import com.example.util.ThemePreferenceManager
import com.example.util.UserProfile
import com.example.util.UserProfileManager
import com.example.util.UserProfileStore
import com.example.util.UserRoleBadge
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoleRbacAndCredentialSecurityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("my_finance_cred_vault", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    @Test
    fun memberRole_blocksAdminOwnerCapabilities() {
        val role = AppAccessRole.FAMILY_MEMBER
        assertTrue(RoleAccessPolicy.isMemberRestricted(role))
        assertFalse(RoleAccessPolicy.canAccessAdminConsole(role))
        assertFalse(RoleAccessPolicy.canManageFamily(role))
        assertFalse(RoleAccessPolicy.canManageWallets(role))
        assertFalse(RoleAccessPolicy.canCustomizeStudio(role))
        assertFalse(RoleAccessPolicy.canManageSecurityBackups(role))
        assertFalse(RoleAccessPolicy.canConfigureAutoSync(role))
        assertFalse(RoleAccessPolicy.canManageDevices(role))
        assertFalse(RoleAccessPolicy.canViewPrivateWalletsInFamily(role))
        assertFalse(RoleAccessPolicy.canViewAdminPortalShortcut(isSignedIn = true, isSuperAdmin = false))
    }

    @Test
    fun familyOwnerIsReadOnlyAdminAndSuperAdminHasFullControl() {
        val owner = AppAccessRole.FAMILY_OWNER
        assertFalse(RoleAccessPolicy.isMemberRestricted(owner))
        assertTrue(RoleAccessPolicy.isAdminReadOnly(owner))
        assertTrue(RoleAccessPolicy.canViewFamilyDetails(owner))
        assertFalse(RoleAccessPolicy.canAccessAdminConsole(owner))
        assertFalse(RoleAccessPolicy.canEditSystemOrAdminControls(owner))
        assertFalse(RoleAccessPolicy.canManageFamily(owner))
        assertFalse(RoleAccessPolicy.canManageWallets(owner))
        assertFalse(RoleAccessPolicy.canCustomizeStudio(owner))
        assertFalse(RoleAccessPolicy.canManageSecurityBackups(owner))
        assertFalse(RoleAccessPolicy.canConfigureAutoSync(owner))
        assertFalse(RoleAccessPolicy.canManageDevices(owner))
        assertFalse(RoleAccessPolicy.canViewPrivateWalletsInFamily(owner))

        // Unknown / unverified null role fails closed
        assertFalse(RoleAccessPolicy.canAccessAdminConsole(null))
        assertFalse(RoleAccessPolicy.canEditSystemOrAdminControls(null))
        assertFalse(RoleAccessPolicy.canManageFamily(null))
        assertFalse(RoleAccessPolicy.canManageWallets(null))
        assertFalse(RoleAccessPolicy.canCustomizeStudio(null))
        assertFalse(RoleAccessPolicy.canManageSecurityBackups(null))
        assertFalse(RoleAccessPolicy.canConfigureAutoSync(null))
        assertFalse(RoleAccessPolicy.canManageDevices(null))
        assertFalse(RoleAccessPolicy.canViewPrivateWalletsInFamily(null))

        val admin = AppAccessRole.SUPER_ADMIN
        assertFalse(RoleAccessPolicy.isAdminReadOnly(admin))
        assertTrue(RoleAccessPolicy.canAccessAdminConsole(admin))
        assertTrue(RoleAccessPolicy.canEditSystemOrAdminControls(admin))
        assertTrue(RoleAccessPolicy.canManageFamily(admin))
        assertTrue(RoleAccessPolicy.canViewFamilyDetails(admin))
        assertTrue(RoleAccessPolicy.canManageWallets(admin))
        assertTrue(RoleAccessPolicy.canCustomizeStudio(admin))
        assertTrue(RoleAccessPolicy.canManageSecurityBackups(admin))
        assertTrue(RoleAccessPolicy.canConfigureAutoSync(admin))
        assertTrue(RoleAccessPolicy.canManageDevices(admin))
        assertTrue(RoleAccessPolicy.canViewPrivateWalletsInFamily(admin))
        assertTrue(RoleAccessPolicy.canViewAdminPortalShortcut(isSignedIn = true, isSuperAdmin = true))
    }

    @Test
    fun saltedPbkdf2PasswordHash_neverStoresPlaintextAndVerifiesConstantTime() {
        val rawPassword = "MyStrong#Password2027"
        val hash1 = CredentialSecurityHelper.hashPasswordSaltedPbkdf2(rawPassword)
        val hash2 = CredentialSecurityHelper.hashPasswordSaltedPbkdf2(rawPassword)

        assertTrue(hash1.startsWith("pbkdf2_sha256\$120000\$"))
        assertFalse(hash1.contains(rawPassword))
        assertTrue(hash1 != hash2) // Random per-hash 16-byte salt
        assertTrue(CredentialSecurityHelper.verifyPasswordSaltedPbkdf2(rawPassword, hash1))
        assertTrue(CredentialSecurityHelper.verifyPasswordSaltedPbkdf2(rawPassword, hash2))
        assertFalse(CredentialSecurityHelper.verifyPasswordSaltedPbkdf2("WrongPass123", hash1))
    }

    @Test
    fun openSshPublicKey_computesValidSha256FingerprintAndRejectsInvalidInput() {
        val validKey = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIMockTestPublicKeyPayload1234567890abcdefABC alamin@laptop"
        val parsed = CredentialSecurityHelper.computeOpenSshFingerprintSha256(validKey)
        assertNotNull(parsed)
        assertEquals("ssh-ed25519", parsed!!.first)
        assertTrue(parsed.second.startsWith("SHA256:"))

        assertNull(CredentialSecurityHelper.computeOpenSshFingerprintSha256("not-an-ssh-key"))
        assertNull(CredentialSecurityHelper.computeOpenSshFingerprintSha256("ssh-ed25519 !!!invalid!!!"))
    }

    @Test
    fun credentialVault_persistsSummaryWithoutPlaintextPassword() {
        val pw = "SuperSecret#99"
        val ssh = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIMockTestPublicKeyPayload1234567890abcdefABC test@device"
        val result = CredentialSecurityHelper.saveEncryptedCredentialMetadata(context, pw, ssh)
        assertTrue(result.isSuccess)
        val summary = result.getOrThrow()
        assertTrue(summary.hasCredentialVerifierHash)
        assertTrue(summary.credentialVerifierPreview.startsWith("PBKDF2-SHA256"))
        assertTrue(summary.sshFingerprintSha256.startsWith("SHA256:"))
        assertFalse(summary.credentialVerifierPreview.contains(pw))

        assertTrue(CredentialSecurityHelper.verifyStoredCredentialPassword(context, pw))
        assertFalse(CredentialSecurityHelper.verifyStoredCredentialPassword(context, "wrong"))

        val rawPrefs = context.getSharedPreferences("my_finance_cred_vault", Context.MODE_PRIVATE).all.toString()
        assertFalse(rawPrefs.contains(pw))
    }

    @Test
    fun updateChecker_offlineAnd403_neverShowsPrivateOrRateLimitWhenOffline() = runBlocking {
        // Offline device reports clear no-internet error instead of repository private/rate limit
        val offlineRes = AppUpdateChecker.resolveHttpFailure(
            statusCode = 403,
            isOnline = false,
            rateLimitRemaining = null,
            repo = "alamin1akash/personal-finance-manager"
        )
        assertTrue(offlineRes.isNetworkError)
        assertTrue(offlineRes.message.contains("No internet", ignoreCase = true))
        assertFalse(offlineRes.message.contains("private", ignoreCase = true))
        assertFalse(offlineRes.message.contains("rate limit", ignoreCase = true))

        // Online 403 also never claims repository is private
        val online403 = AppUpdateChecker.resolveHttpFailure(
            statusCode = 403,
            isOnline = true,
            rateLimitRemaining = "0",
            repo = "alamin1akash/personal-finance-manager"
        )
        assertFalse(online403.message.contains("private", ignoreCase = true))

        assertTrue(AppUpdateChecker.isNetworkFailureException(UnknownHostException("api.github.com")))
    }

    @Test
    fun parseReleaseJson_skipsAndroidTestAndUnsignedApks() {
        val json = """
            {
              "tag_name": "v1.5.0",
              "name": "My Finance v1.5.0",
              "body": "In-app installer fix",
              "html_url": "https://github.com/user/repo/releases/tag/v1.5.0",
              "assets": [
                {
                  "name": "app-debug-androidTest.apk",
                  "size": 1024,
                  "browser_download_url": "https://github.com/user/repo/releases/download/v1.5.0/app-debug-androidTest.apk"
                },
                {
                  "name": "app-release-unsigned.apk",
                  "size": 2048,
                  "browser_download_url": "https://github.com/user/repo/releases/download/v1.5.0/app-release-unsigned.apk"
                },
                {
                  "name": "app-debug.apk",
                  "size": 15000000,
                  "browser_download_url": "https://github.com/user/repo/releases/download/v1.5.0/app-debug.apk"
                }
              ]
            }
        """.trimIndent()
        val info = AppUpdateChecker.parseReleaseJson(json, "1.4.0", preferDebugApk = true)
        assertEquals(
            "https://github.com/user/repo/releases/download/v1.5.0/app-debug.apk",
            info.apkDownloadUrl
        )
    }

    @Test
    fun checkArchiveCompatibility_detectsDowngradeMismatchAndValidUpgrade() {
        val pkg = "com.aistudio.financemanager.ptxrvq"
        val certA = setOf("37:93:45:9B:AA")
        val certB = setOf("11:22:33:44:55")

        val valid = AppUpdateChecker.checkArchiveCompatibility(
            expectedPackageName = pkg,
            archivePackageName = pkg,
            installedVersionCode = 10000L,
            archiveVersionCode = 10200L,
            installedCertSha256s = certA,
            archiveCertSha256s = certA,
            archiveVersionName = "1.2.0"
        )
        assertTrue(valid.isValid)
        assertNull(valid.issue)

        val signingMismatch = AppUpdateChecker.checkArchiveCompatibility(
            expectedPackageName = pkg,
            archivePackageName = pkg,
            installedVersionCode = 10000L,
            archiveVersionCode = 10200L,
            installedCertSha256s = certA,
            archiveCertSha256s = certB
        )
        assertFalse(signingMismatch.isValid)
        assertEquals(ApkPreflightIssue.SIGNING_MISMATCH, signingMismatch.issue)

        val downgrade = AppUpdateChecker.checkArchiveCompatibility(
            expectedPackageName = pkg,
            archivePackageName = pkg,
            installedVersionCode = 10500L,
            archiveVersionCode = 10200L,
            installedCertSha256s = certA,
            archiveCertSha256s = certA
        )
        assertFalse(downgrade.isValid)
        assertEquals(ApkPreflightIssue.VERSION_DOWNGRADE, downgrade.issue)

        val pkgMismatch = AppUpdateChecker.checkArchiveCompatibility(
            expectedPackageName = pkg,
            archivePackageName = "com.other.app",
            installedVersionCode = 100L,
            archiveVersionCode = 200L,
            installedCertSha256s = certA,
            archiveCertSha256s = certA
        )
        assertFalse(pkgMismatch.isValid)
        assertEquals(ApkPreflightIssue.PACKAGE_MISMATCH, pkgMismatch.issue)
    }

    @Test
    fun packageInstallerCallback_emitsConflictAndAbortedEvents() = runBlocking {
        val conflictDeferred = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(5_000L) { AppUpdateChecker.installEvents.first() }
        }
        val conflictIntent = Intent(AppUpdateChecker.ACTION_PACKAGE_INSTALL_RESULT).apply {
            putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_CONFLICT)
            putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "INSTALL_FAILED_UPDATE_INCOMPATIBLE")
        }
        AppUpdateChecker.handleInstallResultBroadcast(context, conflictIntent)
        val conflictEvent = conflictDeferred.await()
        assertTrue(conflictEvent is ApkInstallEvent.Conflict)

        val abortedDeferred = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(5_000L) { AppUpdateChecker.installEvents.first() }
        }
        val abortedIntent = Intent(AppUpdateChecker.ACTION_PACKAGE_INSTALL_RESULT).apply {
            putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_ABORTED)
        }
        AppUpdateChecker.handleInstallResultBroadcast(context, abortedIntent)
        assertTrue(abortedDeferred.await() is ApkInstallEvent.Aborted)
    }

    @Test
    fun multiLanguage_supportsAllEightLanguagesAndPersistsSelection() {
        assertEquals(8, AppLanguage.entries.size)
        val expectedCodes = listOf("en", "bn", "hi", "de", "fr", "it", "es", "ar")
        assertEquals(expectedCodes, AppLanguage.entries.map { it.code })

        AppLanguage.entries.forEach { lang ->
            assertEquals(lang, AppLanguage.fromCodeOrName(lang.code))
            assertEquals(lang, AppLanguage.fromCodeOrName(lang.name))
            assertTrue(Strings.navHome(lang).isNotBlank())
            assertTrue(Strings.language(lang).isNotBlank())
            ThemePreferenceManager.setLanguage(context, lang, userId = "lang_test_user")
            assertEquals(lang, ThemePreferenceManager.getLanguage(context, userId = "lang_test_user"))
        }
        assertEquals("हिन्दी", AppLanguage.HI.nativeName)
        assertEquals("Deutsch", AppLanguage.DE.nativeName)
        assertEquals("Français", AppLanguage.FR.nativeName)
        assertEquals("Italiano", AppLanguage.IT.nativeName)
    }

    @Test
    fun userProfileContactValidation_keepsEmailAndPhoneStrictlySeparated() {
        assertTrue(UserProfile.isValidEmailAddress("alamin1akash@gmail.com"))
        assertFalse(UserProfile.isValidEmailAddress("+8801712345678"))
        assertTrue(UserProfile.isValidPhoneNumber("+880 1712-345678"))
        assertTrue(UserProfile.isValidPhoneNumber("017****56"))
        assertFalse(UserProfile.isValidPhoneNumber("al***@gmail.com"))

        // Auto-heals swapped email in phone slot and phone in email slot
        val (healedEmail, healedPhone) = UserProfile.sanitizeContactPair(
            rawEmail = "+8801712345678",
            rawPhone = "al***@gmail.com"
        )
        assertEquals("al***@gmail.com", healedEmail)
        assertEquals("+8801712345678", healedPhone)

        // Legacy profile JSON with masked email wrongly saved inside phone gets repaired on load
        val legacyJson = """{"userId":"u_1","fullName":"Member","username":"member","email":"","phone":"al***@gmail.com","role":"member"}"""
        val loaded = UserProfile.fromJson(legacyJson, fallbackUserId = "u_1")
        assertEquals("al***@gmail.com", loaded.email)
        assertEquals("", loaded.phone)

        // UserProfileManager.switchUser never puts masked email into phone even if passed to phoneHint
        val manager = UserProfileManager(UserProfileStore(context))
        val switched = manager.switchUser(
            userId = "u_mail_test",
            role = UserRoleBadge.MEMBER,
            phoneHint = "user@example.com"
        )
        assertEquals("user@example.com", switched.email)
        assertEquals("", switched.phone)
    }
}
