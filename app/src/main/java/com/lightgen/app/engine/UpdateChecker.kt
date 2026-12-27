package com.lightgen.app.engine

import com.lightgen.app.BuildConfig
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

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
            UpdateCheckResult(
                checked = true,
                updateAvailable = latestCode > BuildConfig.VERSION_CODE,
                latestVersionName = latestName,
                latestVersionCode = latestCode,
                releaseUrl = releaseUrl
            )
        }.getOrElse { ex ->
            UpdateCheckResult(
                checked = true,
                error = ex.localizedMessage ?: "Network unavailable"
            )
        }
    }
}
