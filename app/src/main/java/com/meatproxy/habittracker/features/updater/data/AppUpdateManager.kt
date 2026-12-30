package com.meatproxy.habittracker.features.updater.data

import android.content.Context
import com.meatproxy.habittracker.BuildConfig
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.updater.domain.AppUpdateInfo
import com.meatproxy.habittracker.features.updater.domain.ReleaseParser
import com.meatproxy.habittracker.features.updater.domain.SemanticVersion
import com.meatproxy.habittracker.features.updater.domain.Sha256Verifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateCheckOutcome {
    data object UpToDate : UpdateCheckOutcome
    data class Available(val info: AppUpdateInfo) : UpdateCheckOutcome
}

/**
 * Self-contained GitHub Releases client & APK downloader with streaming SHA-256 verification.
 * Uses only built-in `HttpURLConnection` (HTTPS-only) and connects exclusively to GitHub Releases
 * for `G4met0n/Stride` when triggered manually or via the opt-in background worker.
 */
@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) {
    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    fun currentVersionName(): String = BuildConfig.VERSION_NAME

    /**
     * Queries GitHub Releases and compares against [BuildConfig.VERSION_NAME].
     * By default (`includePreReleases == false`), only stable releases from `/releases/latest`
     * are considered and pre-releases are strictly rejected.
     */
    suspend fun checkForUpdate(includePreReleasesOverride: Boolean? = null): Result<UpdateCheckOutcome> =
        withContext(Dispatchers.IO) {
            runCatching {
                val includePreReleases = includePreReleasesOverride
                    ?: preferencesRepository.preferences.first().includePreReleases
                val release = if (includePreReleases) {
                    val rawJson = fetchTextHttps(RELEASES_LIST_URL)
                    ReleaseParser.parseLatestFromList(rawJson, includePreReleases = true).getOrThrow()
                } else {
                    val rawJson = fetchTextHttps(LATEST_RELEASE_URL)
                    ReleaseParser.parseLatestRelease(rawJson).getOrThrow()
                }
                val nowMs = dateProvider.nowEpochMs()
                val isNewer = SemanticVersion.isNewer(release.versionName, currentVersionName())

                if (isNewer) {
                    preferencesRepository.recordUpdateCheckResult(
                        checkedAtEpochMs = nowMs,
                        availableVersion = release.versionName,
                    )
                    UpdateCheckOutcome.Available(release)
                } else {
                    preferencesRepository.recordUpdateCheckResult(
                        checkedAtEpochMs = nowMs,
                        availableVersion = null,
                    )
                    UpdateCheckOutcome.UpToDate
                }
            }
        }

    /**
     * Downloads [info]'s APK into `cacheDir/updates/`, verifies its SHA-256 digest against
     * `SHA256SUMS.txt` when available, and returns the verified [File].
     */
    suspend fun downloadAndVerifyUpdate(
        info: AppUpdateInfo,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
        onVerifying: () -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = info.apkFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val targetFile = File(updatesDir, safeName)
            val partFile = File(updatesDir, "$safeName.part")

            // If an already-downloaded file exists and matches the checksum, reuse it cleanly
            val expectedHash = info.checksumDownloadUrl?.let { url ->
                val sums = fetchTextHttps(url)
                Sha256Verifier.parseExpectedHash(sums, info.apkFileName)
            }
            if (targetFile.exists() && expectedHash != null && Sha256Verifier.verifyFile(targetFile, expectedHash)) {
                onProgress(100, targetFile.length(), targetFile.length())
                return@runCatching targetFile
            }

            if (partFile.exists()) partFile.delete()

            val conn = openHttpsConnection(info.apkDownloadUrl, accept = "application/octet-stream")
            try {
                val status = conn.responseCode
                if (status !in 200..299) {
                    throw IOException("Download failed (HTTP $status).")
                }
                val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes
                var downloaded = 0L
                var lastReportedPercent = -1

                conn.inputStream.use { input ->
                    partFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read = input.read(buffer)
                        while (read >= 0) {
                            currentCoroutineContext().ensureActive()
                            if (read > 0) {
                                output.write(buffer, 0, read)
                                downloaded += read
                                val pct = if (contentLength > 0L) {
                                    ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                if (pct != lastReportedPercent) {
                                    lastReportedPercent = pct
                                    onProgress(pct, downloaded, contentLength)
                                }
                            }
                            read = input.read(buffer)
                        }
                    }
                }
            } catch (t: Throwable) {
                partFile.delete()
                throw t
            } finally {
                conn.disconnect()
            }

            onVerifying()
            if (expectedHash != null && !Sha256Verifier.verifyFile(partFile, expectedHash)) {
                partFile.delete()
                throw IOException("APK checksum verification failed. Please retry.")
            }

            // Clean older APKs and atomically promote verified .part file
            updatesDir.listFiles()?.forEach { existing ->
                if (existing != partFile) existing.delete()
            }
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            targetFile
        }
    }

    /**
     * Deletes cached APKs left over from previous updates (called on app startup).
     */
    fun cleanupOldApks() {
        runCatching {
            val dir = File(context.cacheDir, "updates")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private fun fetchTextHttps(urlString: String): String {
        val conn = openHttpsConnection(urlString, accept = "application/vnd.github+json")
        return try {
            val status = conn.responseCode
            if (status == 403 || status == 429) {
                throw IOException("GitHub rate limit reached. Please try again later.")
            }
            if (status !in 200..299) {
                throw IOException("Update check failed (HTTP $status).")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openHttpsConnection(urlString: String, accept: String): HttpURLConnection {
        var currentUrl = urlString
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            val parsed = URL(currentUrl)
            require(parsed.protocol.equals("https", ignoreCase = true)) {
                "Refusing non-HTTPS update URL."
            }
            val conn = (parsed.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "Stride-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect missing Location header.")
                }
                currentUrl = URL(parsed, location).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while contacting GitHub.")
    }

    companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/G4met0n/Stride/releases/latest"
        const val RELEASES_LIST_URL = "https://api.github.com/repos/G4met0n/Stride/releases?per_page=15"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val MAX_REDIRECTS = 5
    }
}
