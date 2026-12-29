package com.lightgen.app.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.lightgen.app.BuildConfig
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object UpdateChecker {

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LightGenConstants.VERSION_JSON_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "${LightGenConstants.APP_NAME}/${BuildConfig.VERSION_NAME}")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                return@withContext UpdateCheckResult(
                    checked = true,
                    error = "HTTP ${conn.responseCode}"
                )
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val latestCode = json.optInt("versionCode", BuildConfig.VERSION_CODE)
            val latestName = json.optString("versionName", BuildConfig.VERSION_NAME)
            val releaseUrl = json.optString("releaseUrl", LightGenConstants.GITHUB_RELEASES_URL)
            val apkUrl = json.optString("apkUrl", "")
            val apkSha256 = json.optString("apkSha256", "")
            val notesArr = json.optJSONArray("changelog")
            val changelog = buildList {
                if (notesArr != null) {
                    for (i in 0 until notesArr.length()) {
                        add(notesArr.optString(i))
                    }
                }
            }
            UpdateCheckResult(
                checked = true,
                updateAvailable = latestCode > BuildConfig.VERSION_CODE,
                latestVersionName = latestName,
                latestVersionCode = latestCode,
                releaseUrl = releaseUrl,
                apkUrl = apkUrl,
                apkSha256 = apkSha256,
                changelog = changelog
            )
        }.getOrElse { ex ->
            UpdateCheckResult(
                checked = true,
                error = ex.localizedMessage ?: "Network unavailable"
            )
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        apkUrl: String,
        expectedSha256: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(apkUrl.startsWith("https://")) { "Invalid update URL" }
            val outFile = File(context.cacheDir, "lightgen-update.apk")
            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "${LightGenConstants.APP_NAME}/${BuildConfig.VERSION_NAME}")
            }
            conn.connect()
            require(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }

            val digest = MessageDigest.getInstance("SHA-256")
            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        digest.update(buf, 0, read)
                        output.write(buf, 0, read)
                    }
                }
            }

            if (expectedSha256.isNotBlank()) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(expectedSha256.trim(), ignoreCase = true)) {
                    outFile.delete()
                    error("SHA-256 verification failed")
                }
            }

            FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                outFile
            )
        }
    }

    fun launchApkInstaller(context: Context, apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
