package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val isUpdateAvailable: Boolean
)

sealed class UpdateCheckResult {
    data class Success(val info: AppReleaseInfo) : UpdateCheckResult()
    data class NotConfigured(val message: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Checks GitHub Releases API (`releases/latest`) for newer My Finance APK builds.
 * Uses only HTTPS + standard ACTION_VIEW download/release handoff (no DCL, no restricted permissions).
 */
object AppUpdateChecker {
    const val DEFAULT_GITHUB_REPO = "alamin1akash/personal-finance-manager"
    private const val PREFS_NAME = "my_finance_update_prefs"
    private const val KEY_GITHUB_REPO = "github_releases_repo"
    private const val KEY_LAST_CHECKED_AT = "last_checked_at"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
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

    fun normalizeRepoSlug(raw: String): String {
        var s = raw.trim()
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
        return AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            releasePageUrl = releasePageUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            isUpdateAvailable = isNewer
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

            client.newCall(request).execute().use { response ->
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

    fun openDownloadOrRelease(context: Context, info: AppReleaseInfo): Boolean {
        val url = info.apkDownloadUrl?.takeIf { it.startsWith("https://") }
            ?: info.releasePageUrl.takeIf { it.startsWith("https://") }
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
