package com.bigdream.mp04camera.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {

    @Test
    fun higherPatchMinorAndMajorAreNewer() {
        assertTrue(isNewerVersion("0.1.1", "0.1.0"))
        assertTrue(isNewerVersion("0.2.0", "0.1.9"))
        assertTrue(isNewerVersion("1.0.0", "0.9.9"))
    }

    @Test
    fun sameOrLowerIsNotNewer() {
        assertFalse(isNewerVersion("0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("0.1.0", "0.2.0"))
    }

    @Test
    fun numbersCompareNumericallyNotAsText() {
        assertTrue(isNewerVersion("0.10.0", "0.9.0"))
    }

    @Test
    fun leadingVAndSuffixAreIgnored() {
        assertTrue(isNewerVersion("v0.3.0", "0.2.0"))
        assertFalse(isNewerVersion("v0.2.0-beta", "0.2.0"))
    }

    @Test
    fun missingPartsCountAsZero() {
        assertFalse(isNewerVersion("1.0", "1.0.0"))
        assertTrue(isNewerVersion("1.0.1", "1.0"))
    }

    @Test
    fun garbageNeverCountsAsNewer() {
        assertFalse(isNewerVersion("abc", "0.1.0"))
    }
}
