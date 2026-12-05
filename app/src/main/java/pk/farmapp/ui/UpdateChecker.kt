package pk.farmapp.ui

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pk.farmapp.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app auto-update (user request 2026-12-05): the app checks the latest
 * GitHub release, and when a newer build exists the user taps "Update" —
 * the APK downloads and the install prompt opens. No more uninstall first,
 * because every build is signed with the same fixed release key.
 *
 * No new dependencies: plain HttpURLConnection + string parsing (the
 * GitHub API JSON is read as text; only "tag_name" and the "versionCode:"
 * line in the release body are needed).
 */
sealed class UpdateCheckResult {
    object NoUpdate : UpdateCheckResult()
    object CheckFailed : UpdateCheckResult()
    data class Available(val versionCode: Int, val tag: String, val downloadUrl: String) : UpdateCheckResult()
}

object UpdateChecker {
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/Farhanjan1/kisan-yar/releases/latest"
    private const val DOWNLOAD_FILE_NAME = "kisan-yar-update.apk"
    private const val PREFS_NAME = "kisan_yar_update"
    private const val KEY_DOWNLOAD_ID = "download_id"
    private const val KEY_TAG = "tag"
    private const val KEY_VERSION_CODE = "version_code"

    /** A download started from any screen, remembered across screens. */
    data class PendingDownload(val id: Long, val tag: String, val versionCode: Int)

    fun downloadUrlForTag(tag: String): String =
        "https://github.com/Farhanjan1/kisan-yar/releases/download/$tag/app-debug.apk"

    /** Latest release from the public GitHub API (no auth needed). */
    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KisanYar-Updater")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext UpdateCheckResult.CheckFailed
            val json = conn.inputStream.bufferedReader().readText()
            val tag = extractJsonString(json, "tag_name") ?: return@withContext UpdateCheckResult.CheckFailed
            // The workflow writes "versionCode: <run number>" in the release
            // body; fall back to the number at the end of the tag.
            val latestCode = extractVersionCode(json) ?: parseRunNumber(tag)
                ?: return@withContext UpdateCheckResult.CheckFailed
            if (latestCode > BuildConfig.VERSION_CODE) {
                UpdateCheckResult.Available(
                    versionCode = latestCode,
                    tag = tag,
                    downloadUrl = downloadUrlForTag(tag)
                )
            } else {
                UpdateCheckResult.NoUpdate
            }
        } catch (_: Exception) {
            // No network, timeout, bad response — never crash, just report.
            UpdateCheckResult.CheckFailed
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    /** The APK file in the public Downloads folder. */
    fun downloadedApkFile(context: Context): File =
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_FILE_NAME)

    /** Enqueues the APK download; returns the DownloadManager id. */
    fun startDownload(context: Context, url: String, tag: String, versionCode: Int): Long {
        // Remove a stale file first so the new download never collides.
        try { downloadedApkFile(context).delete() } catch (_: Exception) { }
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Kisan Yar Update")
            .setDescription("Naya version download ho raha hai")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, DOWNLOAD_FILE_NAME)
            .setMimeType("application/vnd.android.package-archive")
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = dm.enqueue(request)
        // Remember it so the app-level receiver (FarmApp) can open the
        // installer when the download finishes, from any screen.
        storePendingDownload(context, id, tag, versionCode)
        return id
    }

    fun storePendingDownload(context: Context, id: Long, tag: String, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_DOWNLOAD_ID, id).putString(KEY_TAG, tag).putInt(KEY_VERSION_CODE, versionCode).apply()
    }

    fun pendingDownload(context: Context): PendingDownload? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getLong(KEY_DOWNLOAD_ID, -1)
        if (id < 0) return null
        return PendingDownload(id, prefs.getString(KEY_TAG, "") ?: "", prefs.getInt(KEY_VERSION_CODE, 0))
    }

    fun clearPendingDownload(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_DOWNLOAD_ID).apply()
    }

    /** DownloadManager status for a download id, or -1 when unknown. */
    fun downloadStatus(context: Context, id: Long): Int {
        return try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val cursor = dm.query(DownloadManager.Query().setFilterById(id))
            cursor?.use {
                if (it.moveToFirst()) it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else -1
            } ?: -1
        } catch (_: Exception) { -1 }
    }

    /**
     * Opens the install prompt for the downloaded APK. Returns false when
     * the file is missing or when the user must first allow "Install unknown
     * apps" for Kisan Yar (Android 8+) — in that case the system settings
     * page for our app is opened instead, and the user taps Update again
     * after allowing it.
     */
    fun installDownloadedApk(context: Context): Boolean {
        val file = downloadedApkFile(context)
        if (!file.exists()) return false
        return try {
            // canRequestPackageInstalls exists only on Android 8+ (minSdk is
            // 24); on older Android the install prompt needs no such grant.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return false
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Reads "key": "value" from flat JSON text (whitespace tolerant). */
    private fun extractJsonString(json: String, key: String): String? {
        val keyPos = json.indexOf("\"$key\"")
        if (keyPos < 0) return null
        val colonPos = json.indexOf(':', keyPos + key.length + 2)
        if (colonPos < 0) return null
        var i = colonPos + 1
        while (i < json.length && (json[i] == ' ' || json[i] == '\t')) i++
        if (i >= json.length || json[i] != '"') return null
        val end = json.indexOf('"', i + 1)
        if (end < 0) return null
        return json.substring(i + 1, end)
    }

    /** Reads the integer after "versionCode:" in the release body text. */
    private fun extractVersionCode(json: String): Int? {
        val pos = json.indexOf("versionCode:")
        if (pos < 0) return null
        var i = pos + "versionCode:".length
        while (i < json.length && (json[i] == ' ' || json[i] == '\t')) i++
        var j = i
        while (j < json.length && json[j].isDigit()) j++
        if (j == i) return null
        return json.substring(i, j).toIntOrNull()
    }

    /** "v1.2.0-debug-57" -> 57. */
    private fun parseRunNumber(tag: String): Int? {
        val lastDash = tag.lastIndexOf('-')
        if (lastDash < 0) return null
        return tag.substring(lastDash + 1).toIntOrNull()
    }
}
