package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val isUpdateAvailable: Boolean,
    val isRequiredUpdate: Boolean = false
)

sealed class UpdateCheckResult {
    data class Success(val info: AppReleaseInfo) : UpdateCheckResult()
    data class NotConfigured(val message: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed class ApkDownloadResult {
    data class Success(val apkFile: File) : ApkDownloadResult()
    data class Cancelled(val message: String = "Download cancelled.") : ApkDownloadResult()
    data class Error(val message: String) : ApkDownloadResult()
}

sealed class ApkInstallLaunchResult {
    data object Launched : ApkInstallLaunchResult()
    data object NeedsUnknownSourcesPermission : ApkInstallLaunchResult()
    data class Error(val message: String) : ApkInstallLaunchResult()
}

/**
 * Checks GitHub Releases API (`releases/latest`) for newer My Finance APK builds
 * and handles secure HTTPS in-app APK download + Android PackageInstaller handoff.
 */
object AppUpdateChecker {
    const val DEFAULT_GITHUB_REPO = "alamin1akash/personal-finance-manager"
    const val EXTRA_OPEN_HOME_AFTER_UPDATE = "extra_open_home_after_update"
    private const val PREFS_NAME = "my_finance_update_prefs"
    private const val KEY_GITHUB_REPO = "github_releases_repo"
    private const val KEY_LAST_CHECKED_AT = "last_checked_at"
    private const val KEY_PENDING_UPDATE_INSTALL = "pending_update_install"
    private const val KEY_OPEN_HOME_AFTER_UPDATE = "open_home_after_update"
    private const val UPDATES_SUBDIR = "updates"
    private const val UPDATE_APK_FILENAME = "my-finance-update.apk"

    private val apiClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val downloadClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getInstalledVersionName(context: Context, fallbackVersion: String): String {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackVersion
        } catch (_: Exception) {
            fallbackVersion
        }
    }

    fun getConfiguredRepo(context: Context, buildConfigRepo: String = ""): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_REPO, "")?.trim().orEmpty()
        if (saved.isNotBlank() && isValidRepoSlug(saved)) return saved
        val built = buildConfigRepo.trim()
        if (built.isNotBlank() && isValidRepoSlug(built)) return built
        return DEFAULT_GITHUB_REPO
    }

    fun saveConfiguredRepo(context: Context, rawSlug: String): Boolean {
        val cleaned = normalizeRepoSlug(rawSlug)
        if (cleaned.isNotBlank() && !isValidRepoSlug(cleaned)) return false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GITHUB_REPO, cleaned)
            .apply()
        return true
    }

    fun getLastCheckedAt(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECKED_AT, 0L)
    }

    fun markPendingUpdateInstall(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING_UPDATE_INSTALL, true)
            .apply()
    }

    fun consumePendingUpdateInstall(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pending = prefs.getBoolean(KEY_PENDING_UPDATE_INSTALL, false)
        if (pending) {
            prefs.edit().putBoolean(KEY_PENDING_UPDATE_INSTALL, false).apply()
        }
        return pending
    }

    fun markOpenHomeAfterUpdate(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_OPEN_HOME_AFTER_UPDATE, true)
            .putBoolean(KEY_PENDING_UPDATE_INSTALL, false)
            .apply()
    }

    fun consumeOpenHomeAfterUpdate(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val shouldOpen = prefs.getBoolean(KEY_OPEN_HOME_AFTER_UPDATE, false)
        if (shouldOpen) {
            prefs.edit().putBoolean(KEY_OPEN_HOME_AFTER_UPDATE, false).apply()
        }
        return shouldOpen
    }

    fun normalizeRepoSlug(raw: String): String {
        val s = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
        val parts = s.split("/").filter { it.isNotBlank() }
        return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else s
    }

    fun isValidRepoSlug(slug: String): Boolean {
        val regex = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
        return regex.matches(slug.trim())
    }

    fun isAllowedApkUrl(url: String): Boolean {
        val parsed = try {
            java.net.URI(url.trim())
        } catch (_: Exception) {
            return false
        }
        val scheme = parsed.scheme?.lowercase() ?: return false
        val host = parsed.host?.lowercase() ?: return false
        val path = parsed.path?.lowercase() ?: ""
        if (scheme != "https") return false
        val allowedHost = host == "github.com" ||
            host.endsWith(".github.com") ||
            host == "objects.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
        return allowedHost && path.contains(".apk")
    }

    /**
     * Compares semantic-like version strings (e.g. "v1.2.0" vs "1.0" -> +1).
     */
    fun compareVersions(remoteVersion: String, currentVersion: String): Int {
        val remoteParts = extractVersionParts(remoteVersion)
        val currentParts = extractVersionParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun extractVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
    }

    fun isReleaseMarkedRequired(releaseNotes: String, releaseTitle: String): Boolean {
        val combined = "$releaseTitle\n$releaseNotes".uppercase(java.util.Locale.US)
        return combined.contains("[REQUIRED]") ||
            combined.contains("[FORCE]") ||
            combined.contains("[MANDATORY]")
    }

    val FIXED_WHATS_NEW_EN = listOf(
        "In-app automatic update & restart to Home",
        "Wallet Send & Receive for Own Account, Others (UID) & Family",
        "Improved Bank wallet view & Settings Wallet Manager",
        "Security, login keyboard & performance improvements"
    )

    val FIXED_WHATS_NEW_BN = listOf(
        "অ্যাপের ভেতরেই অটো আপডেট ও হোমে রিস্টার্ট সুবিধা",
        "ওয়ালেটে সেন্ড ও রিসিভ (নিজের, UID ও পরিবার)",
        "ব্যাংক ওয়ালেট ডিসপ্লে ও সেটিংস ওয়ালেট ম্যানেজার উন্নতি",
        "লগইন কিবোর্ড, নিরাপত্তা ও পারফরম্যান্স উন্নতি"
    )

    private val TECH_NOISE_KEYWORDS = listOf(
        "kotlin", "built-in", "builtin", "gradle", "ksp", "agp", "robolectric",
        "workflow", "github actions", "lint", "proguard", "manifest", "refactor",
        "chore", "ci/", "ci ", "merge pull", "merge branch", "unit test",
        "dependency", "dependencies", "sdk ", "jvm", "compile"
    )

    /**
     * Extracts clean user-facing headline bullets for "What's New",
     * stripping GitHub boilerplate, URLs, @mentions, and technical/build lines
     * (e.g. "built-in kotlin", Gradle, CI, or test commits).
     */
    fun extractWhatsNewHeadlines(rawNotes: String, maxItems: Int = 6): List<String> {
        if (rawNotes.isBlank()) return emptyList()
        val results = mutableListOf<String>()
        for (rawLine in rawNotes.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val lower = trimmed.lowercase(java.util.Locale.US)
            if (lower.startsWith("## ") || lower.startsWith("# ") ||
                lower.startsWith("### ") ||
                lower.contains("full changelog") ||
                lower.startsWith("new contributors") ||
                lower.contains("made their first contribution") ||
                trimmed.startsWith("---") || trimmed.startsWith("***")
            ) continue

            val line = trimmed
                .replace(Regex("^[-*•+]\\s+"), "")
                .replace(Regex("^\\d+[.)]\\s+"), "")
                .replace(Regex("\\[(REQUIRED|FORCE|MANDATORY)]", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+by\\s+@[A-Za-z0-9-]+\\s+in\\s+https?://\\S+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+in\\s+https?://\\S+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("https?://\\S+"), "")
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .trim()
                .trimEnd('.', ':', ';', '-')
                .trim()

            if (line.length < 4) continue
            val lineLower = line.lowercase(java.util.Locale.US)
            if (TECH_NOISE_KEYWORDS.any { lineLower.contains(it) }) continue

            if (results.none { it.equals(line, ignoreCase = true) }) {
                results.add(line)
            }
            if (results.size >= maxItems) break
        }
        return results
    }

    /**
     * Always returns clean, fixed user-facing What's New headlines when release notes
     * are empty or contain only technical/build commit messages.
     */
    fun resolveWhatsNewHeadlines(rawNotes: String, isBn: Boolean): List<String> {
        val cleaned = extractWhatsNewHeadlines(rawNotes)
        return if (cleaned.isNotEmpty()) cleaned else if (isBn) FIXED_WHATS_NEW_BN else FIXED_WHATS_NEW_EN
    }

    fun parseReleaseJson(jsonBody: String, currentVersion: String): AppReleaseInfo {
        val obj = JSONObject(jsonBody)
        val tagName = obj.optString("tag_name", "").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank { tagName }
        val releaseTitle = obj.optString("name", tagName).ifBlank { tagName }
        val releaseNotes = obj.optString("body", "").trim()
        val releasePageUrl = obj.optString("html_url", "").trim()

        var apkUrl: String? = null
        var apkSize = 0L
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.startsWith("https://")) {
                    apkUrl = downloadUrl
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        val isNewer = versionName.isNotBlank() && compareVersions(versionName, currentVersion) > 0
        val isRequired = isNewer && isReleaseMarkedRequired(releaseNotes, releaseTitle)
        return AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            releasePageUrl = releasePageUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            isUpdateAvailable = isNewer,
            isRequiredUpdate = isRequired
        )
    }

    suspend fun checkLatestRelease(
        context: Context,
        currentVersion: String,
        buildConfigRepo: String = ""
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = getConfiguredRepo(context, buildConfigRepo)
        if (repo.isBlank()) {
            return@withContext UpdateCheckResult.NotConfigured(
                "GitHub repository is not configured. Enter owner/repo (e.g. username/personal-finance-manager)."
            )
        }
        val endpoint = "https://api.github.com/repos/$repo/releases/latest"
        try {
            val request = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MyFinance-Android-App")
                .get()
                .build()

            apiClient.newCall(request).execute().use { response ->
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_LAST_CHECKED_AT, System.currentTimeMillis())
                    .apply()

                when (response.code) {
                    200 -> {
                        val body = response.body?.string().orEmpty()
                        UpdateCheckResult.Success(parseReleaseJson(body, currentVersion))
                    }
                    404 -> UpdateCheckResult.Error("No published GitHub Release found yet for $repo.")
                    403 -> UpdateCheckResult.Error("GitHub API rate limit reached or repository is private.")
                    else -> UpdateCheckResult.Error("Update check failed (HTTP ${response.code}).")
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Unable to reach GitHub Releases.")
        }
    }

    fun getUpdateApkFile(context: Context): File {
        val dir = File(context.cacheDir, UPDATES_SUBDIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, UPDATE_APK_FILENAME)
    }

    fun clearCachedUpdateApk(context: Context) {
        val dir = File(context.cacheDir, UPDATES_SUBDIR)
        if (dir.exists()) {
            dir.listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    suspend fun downloadApkInApp(
        context: Context,
        downloadUrl: String,
        expectedSizeBytes: Long = 0L,
        onProgress: (progress: Float?, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        if (!isAllowedApkUrl(downloadUrl)) {
            return@withContext ApkDownloadResult.Error("Invalid or insecure APK download URL.")
        }
        val targetFile = getUpdateApkFile(context)
        val tempFile = File(targetFile.parentFile, "$UPDATE_APK_FILENAME.part")
        if (tempFile.exists()) tempFile.delete()
        if (targetFile.exists()) targetFile.delete()

        try {
            val request = Request.Builder()
                .url(downloadUrl)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .header("User-Agent", "MyFinance-Android-App")
                .get()
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext ApkDownloadResult.Error("Download failed (HTTP ${response.code}).")
                }
                val body = response.body
                    ?: return@withContext ApkDownloadResult.Error("Empty download response.")

                val reportedTotal = body.contentLength()
                val totalBytes = when {
                    reportedTotal > 0L -> reportedTotal
                    expectedSizeBytes > 0L -> expectedSizeBytes
                    else -> -1L
                }

                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                var lastReportTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            if (!currentCoroutineContext().isActive) {
                                tempFile.delete()
                                return@withContext ApkDownloadResult.Cancelled()
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastReportTime >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastReportTime = now
                                val fraction = if (totalBytes > 0L) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else null
                                onProgress(fraction, downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Error("Downloaded APK file is empty.")
                }
                if (reportedTotal > 0L && downloaded != reportedTotal) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Error("Download incomplete. Please retry.")
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(1f, downloaded, if (totalBytes > 0L) totalBytes else downloaded)
                ApkDownloadResult.Success(targetFile)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            tempFile.delete()
            ApkDownloadResult.Cancelled()
        } catch (e: Exception) {
            tempFile.delete()
            ApkDownloadResult.Error(e.localizedMessage ?: "Failed to download APK.")
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): ApkInstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return ApkInstallLaunchResult.Error("Update file is missing. Please download again.")
        }
        if (!canInstallPackages(context)) {
            return ApkInstallLaunchResult.NeedsUnknownSourcesPermission
        }
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            markPendingUpdateInstall(context)
            context.startActivity(installIntent)
            ApkInstallLaunchResult.Launched
        } catch (e: Exception) {
            ApkInstallLaunchResult.Error(e.localizedMessage ?: "Could not start package installer.")
        }
    }

    fun openReleasePageFallback(context: Context, info: AppReleaseInfo): Boolean {
        val url = info.releasePageUrl.takeIf { it.startsWith("https://") }
            ?: return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
        else "${bytes / 1024L} KB"
    }
}
