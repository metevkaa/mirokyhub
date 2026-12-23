package org.metevka.releases.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionNameTest {

    @Test
    fun newerBetaBuildIsDetected() {
        assertTrue(VersionName.isNewer("v0.2.0-beta.2", "0.2.0-beta.1"))
        assertTrue(VersionName.isNewer("v0.2.0-beta.10", "0.2.0-beta.2"))
        assertFalse(VersionName.isNewer("v0.2.0-beta.1", "0.2.0-beta.2"))
    }

    @Test
    fun sameVersionWithOrWithoutVIsNotAnUpdate() {
        assertFalse(VersionName.isNewer("v0.2.0-beta.1", "0.2.0-beta.1"))
        assertFalse(VersionName.isNewer("0.2.0-beta.1", "0.2.0-beta.1"))
        assertEquals(0, VersionName.compare("v0.2.0", "0.2.0"))
    }

    @Test
    fun stableReleaseIsNewerThanPrerelease() {
        assertTrue(VersionName.isNewer("v0.2.0", "0.2.0-beta.1"))
        assertFalse(VersionName.isNewer("v0.2.0-beta.1", "0.2.0"))
        assertTrue(VersionName.isNewer("v0.2.20-beta", "0.2.20-alpha.9"))
        assertTrue(VersionName.isNewer("v0.2.0-beta.1", "0.2.0-beta"))
    }

    @Test
    fun coreSegmentsAreComparedNumerically() {
        assertTrue(VersionName.isNewer("v0.10.0", "0.9.9"))
        assertTrue(VersionName.isNewer("v1.0", "0.99.99"))
        assertFalse(VersionName.isNewer("v0.9.10", "0.10.0"))
        assertEquals(0, VersionName.compare("1.2", "1.2.0"))
    }

    @Test
    fun prereleaseIdentifiersFollowSemverOrdering() {
        assertTrue(VersionName.isNewer("v1.0.0-beta.1", "1.0.0-alpha.9"))
        assertTrue(VersionName.isNewer("v1.0.0-alpha.10", "1.0.0-alpha.2"))
        assertTrue(VersionName.isNewer("v1.0.0-1", "1.0.0-0"))
        assertTrue(VersionName.isNewer("v1.0.0-alpha", "1.0.0-1"))
        assertFalse(VersionName.isNewer("v1.0.0-alpha", "1.0.0-beta"))
    }

    @Test
    fun buildMetadataIsIgnored() {
        assertEquals(0, VersionName.compare("v1.2.3+abc", "1.2.3+xyz"))
        assertTrue(VersionName.isNewer("v1.2.4+abc", "1.2.3+xyz"))
    }

    @Test
    fun updateButtonAppearsWhenLatestReleaseDiffersFromInstalled() {
        assertTrue(VersionName.differs("v0.0.4", "0.0.3"))
        assertTrue(VersionName.differs("v0.0.3", "0.0.4"))
        assertTrue(VersionName.differs("0.0.2", "0.0.3"))
        assertFalse(VersionName.differs("v0.0.3", "0.0.3"))
        assertFalse(VersionName.differs("0.0.3", "0.0.3"))
        assertFalse(VersionName.differs("v1.2.0+abc", "1.2.0+xyz"))
        assertTrue(VersionName.differs("nightly", "0.0.3"))
        assertFalse(VersionName.differs("vnightly", "nightly"))
    }

    @Test
    fun malformedVersionsNeverTriggerAnUpdate() {
        assertNull(VersionName.compare("nightly", "0.2.0-beta.1"))
        assertNull(VersionName.compare("v", "0.2.0"))
        assertFalse(VersionName.isNewer("latest", "0.2.0-beta.1"))
        assertEquals("0.2.0-beta.1", VersionName.displayName("v0.2.0-beta.1"))
        assertEquals("0.2.0-beta.1", VersionName.displayName("0.2.0-beta.1"))
    }
}
