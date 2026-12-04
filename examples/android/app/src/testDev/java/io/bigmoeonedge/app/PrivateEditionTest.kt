package io.bigmoeonedge.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** DarkProof: the GitHub build is the Private edition: nothing configured to report anywhere. */
class PrivateEditionTest {
    @Test fun theGithubBuildReportsNothing() {
        assertTrue(BuildConfig.PRIVATE_EDITION)
        assertFalse(BuildConfig.REPORTS)
        assertFalse(BuildConfig.RELEASE_UPDATES)
        assertEquals("", BuildConfig.REPORT_FORM_URL)
        assertEquals("", BuildConfig.REPORT_EMAIL)
    }
}
