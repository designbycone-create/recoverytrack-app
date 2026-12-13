package org.recoverytrack.app.logic

object AppReleaseInfo {
    const val VERSION_NAME = "1.0.1"
    const val VERSION_CODE = 2
    const val USER_AGENT = "RecoveryTrack-Android/$VERSION_NAME"
    const val SUBSCRIBE_URL = "https://recoverytrack.org/api/app/subscribe"
    const val LATEST_URL = "https://recoverytrack.org/api/app/latest"
    const val MEETINGS_SEARCH_URL = "https://recoverytrack.org/api/meetings/search"
    const val UPDATE_CACHE_MS = 6L * 60L * 60L * 1000L

    const val DOWNLOAD_PREFIX_SITE = "https://recoverytrack.org/"
    const val DOWNLOAD_PREFIX_GITHUB =
        "https://github.com/designbycone-create/recoverytrack-app/"
}
