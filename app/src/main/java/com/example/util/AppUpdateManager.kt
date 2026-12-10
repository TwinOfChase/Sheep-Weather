package com.example.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class UpdateCheckResult(
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isUpdateAvailable: Boolean,
    val isError: Boolean = false,
    val errorMessage: String? = null
)

object AppUpdateManager {
    private const val DEFAULT_GITHUB_REPO = "TwinOfChase/Sheep-Weather"
    private const val FALLBACK_DIRECT_APK_URL = "https://github.com/TwinOfChase/Sheep-Weather/releases/latest/download/SheepWeather-v2.7.3.apk"
    private const val FALLBACK_RELEASES_WEB_URL = "https://github.com/TwinOfChase/Sheep-Weather/releases/latest"

    const val PRO_GITHUB_REPO = "TwinOfChase/Sheep-Weather-Pro"
    const val PRO_RELEASE_TAG = "V.1.0.0"
    const val PRO_RELEASE_PAGE_URL = "https://github.com/TwinOfChase/Sheep-Weather-Pro/releases/tag/V.1.0.0"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getCurrentVersion(): String {
        return try {
            BuildConfig.VERSION_NAME
        } catch (_: Throwable) {
            "2.7.3"
        }
    }

    suspend fun checkForUpdates(customRepo: String? = null): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVer = getCurrentVersion()
        val repo = if (!customRepo.isNullOrBlank()) customRepo.trim() else DEFAULT_GITHUB_REPO
        val apiUrl = "https://api.github.com/repos/$repo/releases/latest"

        try {
            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "SheepWeather-Android")
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string()

            if (response.isSuccessful && !body.isNullOrBlank()) {
                val json = JSONObject(body)
                val rawTagName = json.optString("tag_name", "").trim()
                val cleanLatestVer = sanitizeVersion(rawTagName).ifBlank { currentVer }
                val releaseName = json.optString("name", "Version $cleanLatestVer")
                val releaseBody = json.optString("body", "Bug fixes and performance improvements.")

                val apkUrl = extractApkUrlFromReleaseJson(body)
                    ?: json.optString("html_url", FALLBACK_RELEASES_WEB_URL)

                val isAvailable = compareVersions(cleanLatestVer, currentVer) > 0

                return@withContext UpdateCheckResult(
                    currentVersion = currentVer,
                    latestVersion = cleanLatestVer,
                    releaseTitle = releaseName,
                    releaseNotes = releaseBody.take(400),
                    downloadUrl = apkUrl,
                    isUpdateAvailable = isAvailable
                )
            } else {
                // Return structured fallback
                return@withContext UpdateCheckResult(
                    currentVersion = currentVer,
                    latestVersion = currentVer,
                    releaseTitle = "Sheep Weather v$currentVer (Latest)",
                    releaseNotes = "You are running the latest version from this build repository.",
                    downloadUrl = "https://github.com/$repo/releases",
                    isUpdateAvailable = false
                )
            }
        } catch (e: Exception) {
            return@withContext UpdateCheckResult(
                currentVersion = currentVer,
                latestVersion = currentVer,
                releaseTitle = "Sheep Weather v$currentVer",
                releaseNotes = "Could not reach update server. You can download the latest APK directly below.",
                downloadUrl = FALLBACK_DIRECT_APK_URL,
                isUpdateAvailable = false,
                isError = true,
                errorMessage = e.localizedMessage
            )
        }
    }

    /**
     * Resolves the direct APK asset URL from the Sheep Weather Pro GitHub release,
     * checking latest first and falling back to tag V.1.0.0, then the release page URL.
     */
    suspend fun resolveProApkDownloadUrl(): String = withContext(Dispatchers.IO) {
        val candidateApiUrls = listOf(
            "https://api.github.com/repos/$PRO_GITHUB_REPO/releases/latest",
            "https://api.github.com/repos/$PRO_GITHUB_REPO/releases/tags/$PRO_RELEASE_TAG"
        )
        for (apiUrl in candidateApiUrls) {
            try {
                val request = Request.Builder()
                    .url(apiUrl)
                    .header("Accept", "application/vnd.github.v3+json")
                    .header("User-Agent", "SheepWeather-Android")
                    .build()
                val response = httpClient.newCall(request).execute()
                val body = response.body?.string()
                if (response.isSuccessful && !body.isNullOrBlank()) {
                    val apkUrl = extractApkUrlFromReleaseJson(body)
                    if (!apkUrl.isNullOrBlank()) {
                        return@withContext apkUrl
                    }
                }
            } catch (_: Exception) {
                // Try next candidate or fall back cleanly to the GitHub release page
            }
        }
        PRO_RELEASE_PAGE_URL
    }

    suspend fun startProUpgradeDownload(context: Context): String {
        val downloadTarget = resolveProApkDownloadUrl()
        withContext(Dispatchers.Main) {
            startApkDownload(
                context = context,
                downloadUrl = downloadTarget,
                destinationFileName = "SheepWeatherPro-latest.apk",
                notificationTitle = "Sheep Weather Pro",
                notificationDescription = "Downloading free Sheep Weather Pro APK...",
                fallbackWebUrl = PRO_RELEASE_PAGE_URL
            )
        }
        return downloadTarget
    }

    internal fun extractApkUrlFromReleaseJson(jsonBody: String): String? {
        return try {
            val json = JSONObject(jsonBody)
            val assets = json.optJSONArray("assets") ?: return null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val url = asset.optString("browser_download_url", "")
                    if (url.isNotBlank()) return url
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Downloads and initiates APK installation.
     * Uses DownloadManager when available, with browser intent fallback.
     */
    fun startApkDownload(
        context: Context,
        downloadUrl: String? = null,
        destinationFileName: String = "SheepWeather-latest.apk",
        notificationTitle: String = "Sheep Weather Update",
        notificationDescription: String = "Downloading latest Sheep Weather APK...",
        fallbackWebUrl: String = FALLBACK_RELEASES_WEB_URL
    ) {
        val targetUrl = if (!downloadUrl.isNullOrBlank()) downloadUrl else FALLBACK_DIRECT_APK_URL

        try {
            val uri = Uri.parse(targetUrl)

            // If it's a direct APK link, try system DownloadManager
            if (targetUrl.endsWith(".apk", ignoreCase = true)) {
                val request = DownloadManager.Request(uri).apply {
                    setTitle(notificationTitle)
                    setDescription(notificationDescription)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, destinationFileName)
                    setMimeType("application/vnd.android.package-archive")
                }

                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                if (dm != null) {
                    dm.enqueue(request)
                    Toast.makeText(context, "Downloading APK to Downloads folder...", Toast.LENGTH_LONG).show()
                    return
                }
            }

            // Browser intent fallback
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Toast.makeText(context, "Opening APK download...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUrl)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallbackIntent)
            } catch (ex: Exception) {
                Toast.makeText(context, "Failed to start download: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun sanitizeVersion(raw: String): String {
        val match = Regex("""\d+(\.\d+)+""").find(raw)
        return match?.value ?: raw.replace(Regex("""[^0-9.]"""), "").trim()
    }

    private fun compareVersions(v1: String, v2: String): Int {
        val parts1 = sanitizeVersion(v1).split(".").mapNotNull { it.trim().toIntOrNull() }
        val parts2 = sanitizeVersion(v2).split(".").mapNotNull { it.trim().toIntOrNull() }
        val length = maxOf(parts1.size, parts2.size)
        for (i in 0 until length) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }
        return 0
    }
}
