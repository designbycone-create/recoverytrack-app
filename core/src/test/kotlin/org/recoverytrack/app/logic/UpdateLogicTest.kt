package org.recoverytrack.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    private val sample = """
        {
          "versionCode": 3,
          "versionName": "1.0.2",
          "downloadUrl": "https://recoverytrack.org/app/download",
          "releaseNotes": "A quieter reminder."
        }
    """.trimIndent()

    @Test
    fun parsesLatestJson() {
        val release = UpdateLogic.parseRemoteRelease(sample)
        requireNotNull(release)
        assertEquals(3, release.versionCode)
        assertEquals("1.0.2", release.versionName)
        assertEquals("https://recoverytrack.org/app/download", release.downloadUrl)
        assertEquals("A quieter reminder.", release.releaseNotes)
    }

    @Test
    fun malformedLatestJsonIsSilent() {
        assertNull(UpdateLogic.parseRemoteRelease("not-json"))
        assertNull(UpdateLogic.parseRemoteRelease("""{"versionName":"1.0.2"}"""))
        assertNull(UpdateLogic.parseRemoteRelease("""{"versionCode":"two","versionName":"1","downloadUrl":"https://recoverytrack.org/a"}"""))
    }

    @Test
    fun versionComparisonUsesVersionCode() {
        assertTrue(UpdateLogic.shouldShowUpdateBanner(3, AppReleaseInfo.VERSION_CODE, 0))
        assertFalse(UpdateLogic.shouldShowUpdateBanner(2, 2, 0))
        assertFalse(UpdateLogic.shouldShowUpdateBanner(1, 2, 0))
        assertFalse(UpdateLogic.shouldShowUpdateBanner(3, 2, 3))
        assertTrue(UpdateLogic.shouldShowUpdateBanner(4, 2, 3))
    }

    @Test
    fun bannerCopyIncludesVersion() {
        assertEquals(
            "Update available (v1.0.2) — Tap to download",
            UpdateLogic.bannerLabel("1.0.2"),
        )
    }

    @Test
    fun downloadUrlMustStayOnKnownHttpsHosts() {
        assertTrue(UpdateLogic.isAllowedDownloadUrl("https://recoverytrack.org/app/download"))
        assertTrue(
            UpdateLogic.isAllowedDownloadUrl(
                "https://github.com/designbycone-create/recoverytrack-app/releases/download/v1.0.1/RecoveryTrack.apk",
            ),
        )
        assertFalse(UpdateLogic.isAllowedDownloadUrl("http://recoverytrack.org/app/download"))
        assertFalse(UpdateLogic.isAllowedDownloadUrl("https://recoverytrack.org.evil.com/app"))
        assertFalse(UpdateLogic.isAllowedDownloadUrl("https://example.com/recoverytrack.org/app"))
        assertFalse(UpdateLogic.isAllowedDownloadUrl("https://github.com/designbycone-create/recoverytrack-app-evil/x"))
        assertFalse(UpdateLogic.isAllowedDownloadUrl("https://user@recoverytrack.org/app"))
        assertFalse(UpdateLogic.isAllowedDownloadUrl("https://recoverytrack.org/app download"))
    }

    @Test
    fun updateCheckIsCachedForSixHours() {
        val now = 1_700_000_000_000L
        assertTrue(UpdateLogic.shouldFetchLatest(0L, now))
        assertFalse(UpdateLogic.shouldFetchLatest(now - 60_000L, now))
        assertTrue(UpdateLogic.shouldFetchLatest(now - AppReleaseInfo.UPDATE_CACHE_MS, now))
    }
}
