package org.recoverytrack.app

import org.junit.Assert.assertEquals
import org.junit.Test
import org.recoverytrack.app.logic.AppReleaseInfo

class BuildIdentityTest {
    @Test
    fun releaseIdentityMatchesTheApp() {
        assertEquals(AppReleaseInfo.VERSION_NAME, BuildConfig.VERSION_NAME)
        assertEquals(AppReleaseInfo.VERSION_CODE, BuildConfig.VERSION_CODE)
        assertEquals("org.recoverytrack.app", BuildConfig.APPLICATION_ID)
    }
}
