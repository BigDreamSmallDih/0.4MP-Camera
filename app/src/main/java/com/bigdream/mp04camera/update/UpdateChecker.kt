package com.bigdream.mp04camera.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private const val LATEST_RELEASE_URL = "https://api.github.com/repos/BigDreamSmallDih/0.4MP-Camera/releases/latest"
private const val TIMEOUT_MILLIS = 8_000

sealed interface UpdateResult {
    data object UpToDate : UpdateResult
    data class Available(val release: ReleaseInfo) : UpdateResult
    data class Failed(val reason: String) : UpdateResult
}

object UpdateChecker {

    suspend fun check(currentVersion: String): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MILLIS
                readTimeout = TIMEOUT_MILLIS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "0.4MP-Camera")
            }
            try {
                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = connection.inputStream.bufferedReader().use { it.readText() }
                        val release = parseRelease(body) ?: return@withContext UpdateResult.Failed("unreadable response")
                        if (isNewerVersion(release.version, currentVersion)) UpdateResult.Available(release) else UpdateResult.UpToDate
                    }
                    // GitHub answers 404 while the repository has no published release yet.
                    HttpURLConnection.HTTP_NOT_FOUND -> UpdateResult.UpToDate
                    else -> UpdateResult.Failed("HTTP $code")
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            UpdateResult.Failed(t.javaClass.simpleName)
        }
    }

    fun installedVersion(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "0"
}

object UpdateInstaller {

    /** Hands the APK to the system downloader; its finished notification opens the installer. */
    fun download(context: Context, release: ReleaseInfo): Boolean {
        val apkUrl = release.apkUrl ?: return openReleasePage(context, release)
        return runCatching {
            val request = DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("0.4MP Camera ${release.version}")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "0.4MP-Camera-${release.version}.apk")
            context.getSystemService(DownloadManager::class.java).enqueue(request)
            true
        }.getOrDefault(false)
    }

    private fun openReleasePage(context: Context, release: ReleaseInfo): Boolean =
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.pageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
}
