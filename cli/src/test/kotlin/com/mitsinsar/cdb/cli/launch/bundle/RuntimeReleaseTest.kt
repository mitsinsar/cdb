package com.mitsinsar.cdb.cli.launch.bundle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RuntimeReleaseTest {
    private fun majorOf(version: String): Int? = parseRuntimeRelease("JAVA_VERSION=\"$version\"").javaMajor

    @Test
    fun `reads the java major from a modern and an old version`() {
        assertEquals(21, majorOf("21.0.11"))
        assertEquals(17, majorOf("17"))
        assertEquals(8, majorOf("1.8.0_352"))
    }

    @Test
    fun `reads the runtime modules`() {
        val release = parseRuntimeRelease("JAVA_VERSION=\"21.0.1\"\nMODULES=\"java.base java.desktop java.instrument\"")

        assertEquals(setOf("java.base", "java.desktop", "java.instrument"), release.modules)
    }

    @Test
    fun `leaves the modules unknown when the release does not list them`() {
        assertNull(parseRuntimeRelease("JAVA_VERSION=\"21.0.1\"").modules)
    }

    @Test
    fun `answers no version when JAVA_VERSION is unreadable`() {
        assertNull(parseRuntimeRelease("MODULES=\"java.base\"").javaMajor)
        assertNull(majorOf("banana"))
    }
}
