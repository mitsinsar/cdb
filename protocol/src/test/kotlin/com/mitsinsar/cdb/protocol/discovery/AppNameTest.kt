package com.mitsinsar.cdb.protocol.discovery

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppNameTest {
    @Test
    fun `uses the simple name of the main class when the command names one`() {
        val name = appNameOf("com.example.desktop.MainKt --verbose")

        assertEquals("MainKt", name)
    }

    @Test
    fun `uses the jar file name without extension when the app is launched from a jar`() {
        val name = appNameOf("build/compose/jars/MyApp-1.0.jar --verbose")

        assertEquals("MyApp-1.0", name)
    }

    @Test
    fun `falls back to java when the command is unknown`() {
        val names = listOf(appNameOf(null), appNameOf("  "))

        assertEquals(listOf("java", "java"), names)
    }
}
