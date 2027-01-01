package com.example

import com.example.data.model.BillFrequency
import com.example.data.model.RecurringBill
import com.example.util.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
class AppUpdateAndRecurringBillTest {

    @Test
    fun compareVersions_handlesPrefixesAndMultiSegments() {
        assertTrue(AppUpdateChecker.compareVersions("v1.2.0", "1.0") > 0)
        assertTrue(AppUpdateChecker.compareVersions("1.0.1", "1.0") > 0)
        assertEquals(0, AppUpdateChecker.compareVersions("v1.0.0", "1.0"))
        assertTrue(AppUpdateChecker.compareVersions("0.9.9", "1.0") < 0)
    }

    @Test
    fun normalizeAndValidateRepoSlug_handlesUrlsAndSlugs() {
        assertEquals(
            "alamin/my-finance",
            AppUpdateChecker.normalizeRepoSlug("https://github.com/alamin/my-finance.git")
        )
        assertEquals(
            "alamin/my-finance",
            AppUpdateChecker.normalizeRepoSlug("github.com/alamin/my-finance/")
        )
        assertTrue(AppUpdateChecker.isValidRepoSlug("alamin/my-finance"))
        assertFalse(AppUpdateChecker.isValidRepoSlug("not-a-repo"))
        assertFalse(AppUpdateChecker.isValidRepoSlug("a/b/c"))
    }

    @Test
    fun parseReleaseJson_extractsApkAssetAndUpdateFlag() {
        val json = """
            {
              "tag_name": "v1.3.0",
              "name": "My Finance v1.3.0",
              "body": "Added Recurring Bills and Budget Alerts",
              "html_url": "https://github.com/user/repo/releases/tag/v1.3.0",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 12582912,
                  "browser_download_url": "https://github.com/user/repo/releases/download/v1.3.0/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdateChecker.parseReleaseJson(json, "1.0")
        assertTrue(info.isUpdateAvailable)
        assertEquals("1.3.0", info.versionName)
        assertEquals(
            "https://github.com/user/repo/releases/download/v1.3.0/app-debug.apk",
            info.apkDownloadUrl
        )
        assertEquals("12.0 MB", AppUpdateChecker.formatFileSize(info.apkSizeBytes))
        assertFalse(info.isRequiredUpdate)

        val sameVersionInfo = AppUpdateChecker.parseReleaseJson(json, "1.3.0")
        assertFalse(sameVersionInfo.isUpdateAvailable)
        assertFalse(sameVersionInfo.isRequiredUpdate)
    }

    @Test
    fun isAllowedApkUrl_enforcesHttpsGithubHostAndApkPath() {
        assertTrue(
            AppUpdateChecker.isAllowedApkUrl(
                "https://github.com/alamin1akash/personal-finance-manager/releases/download/v1.3.0/app-debug.apk"
            )
        )
        assertTrue(
            AppUpdateChecker.isAllowedApkUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345/app.apk?sig=abc"
            )
        )
        assertFalse(
            AppUpdateChecker.isAllowedApkUrl(
                "http://github.com/alamin1akash/personal-finance-manager/releases/download/v1.3.0/app-debug.apk"
            )
        )
        assertFalse(
            AppUpdateChecker.isAllowedApkUrl(
                "https://evil.example.com/app-debug.apk"
            )
        )
        assertFalse(
            AppUpdateChecker.isAllowedApkUrl(
                "https://github.com/alamin1akash/personal-finance-manager/releases/tag/v1.3.0"
            )
        )
    }

    @Test
    fun isReleaseMarkedRequired_detectsForceTags() {
        val json = """
            {
              "tag_name": "v2.0.0",
              "name": "Critical Security Release [REQUIRED]",
              "body": "Important database sync upgrade",
              "html_url": "https://github.com/user/repo/releases/tag/v2.0.0",
              "assets": []
            }
        """.trimIndent()
        val info = AppUpdateChecker.parseReleaseJson(json, "1.0")
        assertTrue(info.isUpdateAvailable)
        assertTrue(info.isRequiredUpdate)
        assertTrue(AppUpdateChecker.isReleaseMarkedRequired("[FORCE] Please update", "v1.4.0"))
        assertFalse(AppUpdateChecker.isReleaseMarkedRequired("Bug fixes and polish", "v1.4.0"))
    }

    @Test
    fun extractWhatsNewHeadlines_returnsOnlyCleanHeadlines() {
        val raw = """
            ## What's Changed
            * Added in-app APK updater by @alamin in https://github.com/user/repo/pull/12
            - **Login keyboard scroll fix** [REQUIRED]
            1. Renamed Other wallet category to Crypto
            
            ## New Contributors
            * @someone made their first contribution in https://github.com/user/repo/pull/13
            
            **Full Changelog**: https://github.com/user/repo/compare/v1.0...v1.1
        """.trimIndent()

        val items = AppUpdateChecker.extractWhatsNewHeadlines(raw)
        assertEquals(
            listOf(
                "Added in-app APK updater",
                "Login keyboard scroll fix",
                "Renamed Other wallet category to Crypto"
            ),
            items
        )

        val techOnly = """
            * Support built-in Kotlin AGP plugin
            * Bump Gradle wrapper and Robolectric
            **Full Changelog**: https://github.com/user/repo/compare/v1.0...v1.1
        """.trimIndent()
        assertTrue(AppUpdateChecker.extractWhatsNewHeadlines(techOnly).isEmpty())
        assertEquals(
            AppUpdateChecker.FIXED_WHATS_NEW_EN,
            AppUpdateChecker.resolveWhatsNewHeadlines(techOnly, isBn = false)
        )
        assertEquals(
            AppUpdateChecker.FIXED_WHATS_NEW_BN,
            AppUpdateChecker.resolveWhatsNewHeadlines(techOnly, isBn = true)
        )
    }

    @Test
    fun packageReplacedReceiver_marksOpenHomeAfterUpdateAndConsumesOnce() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        AppUpdateChecker.consumeOpenHomeAfterUpdate(context)
        AppUpdateChecker.markPendingUpdateInstall(context)
        assertTrue(AppUpdateChecker.consumePendingUpdateInstall(context))
        assertFalse(AppUpdateChecker.consumePendingUpdateInstall(context))

        val receiver = com.example.service.PackageReplacedReceiver()
        receiver.onReceive(context, android.content.Intent(android.content.Intent.ACTION_MY_PACKAGE_REPLACED))

        assertTrue(AppUpdateChecker.consumeOpenHomeAfterUpdate(context))
        assertFalse(AppUpdateChecker.consumeOpenHomeAfterUpdate(context))
    }

    @Test
    fun recurringBill_advancesCycleAndCalculatesDaysUntilDue() {
        val base = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val monthly = RecurringBill(
            title = "Rent",
            amount = 15000.0,
            accountId = 1L,
            frequency = BillFrequency.MONTHLY,
            nextDueDateMillis = base
        )
        val nextCal = Calendar.getInstance().apply { timeInMillis = monthly.computeNextDueDate() }
        assertEquals(Calendar.FEBRUARY, nextCal.get(Calendar.MONTH))
        assertEquals(15, nextCal.get(Calendar.DAY_OF_MONTH))

        val weekly = monthly.copy(frequency = BillFrequency.WEEKLY)
        assertEquals(base + 7L * 24L * 60L * 60L * 1000L, weekly.computeNextDueDate())

        val twoDaysEarlier = base - 2L * 24L * 60L * 60L * 1000L
        assertEquals(2, monthly.daysUntilDue(twoDaysEarlier))
    }
}
