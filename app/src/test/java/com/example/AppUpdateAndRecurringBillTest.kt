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
