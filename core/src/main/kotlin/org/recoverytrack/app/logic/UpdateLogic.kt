package org.recoverytrack.app.logic

import org.json.JSONObject

data class RemoteRelease(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String,
)

object UpdateLogic {
    fun parseRemoteRelease(json: String): RemoteRelease? {
        return try {
            val obj = JSONObject(json)
            if (!obj.has("versionCode") || !obj.has("versionName") || !obj.has("downloadUrl")) {
                return null
            }
            val code = obj.getInt("versionCode")
            val name = obj.getString("versionName").trim()
            val url = obj.getString("downloadUrl").trim()
            if (name.isEmpty() || url.isEmpty() || code < 1) return null
            RemoteRelease(
                versionCode = code,
                versionName = name,
                downloadUrl = url,
                releaseNotes = obj.optString("releaseNotes", ""),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun shouldFetchLatest(lastFetchedAtMillis: Long, nowMillis: Long): Boolean {
        if (lastFetchedAtMillis <= 0L) return true
        return nowMillis - lastFetchedAtMillis >= AppReleaseInfo.UPDATE_CACHE_MS
    }

    fun shouldShowUpdateBanner(
        remoteVersionCode: Int,
        currentVersionCode: Int,
        dismissedVersionCode: Int,
    ): Boolean {
        return remoteVersionCode > currentVersionCode && remoteVersionCode != dismissedVersionCode
    }

    fun isAllowedDownloadUrl(url: String): Boolean {
        if (url.isEmpty() || url.any { it.isWhitespace() }) return false
        if ('@' in url || '\\' in url) return false
        return url.startsWith(AppReleaseInfo.DOWNLOAD_PREFIX_SITE) ||
            url.startsWith(AppReleaseInfo.DOWNLOAD_PREFIX_GITHUB)
    }

    fun bannerLabel(versionName: String): String {
        return "Update available (v$versionName) — Tap to download"
    }
}
