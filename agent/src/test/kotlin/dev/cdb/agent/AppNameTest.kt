package dev.cdb.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppNameTest {
    @Test
    fun `uses the simple name of the main class when the command names one`() {
        val name = appNameOf("com.example.desktop.MainKt --verbose")

        assertEquals("MainKt", name)
    }

    @Test
    fun `falls back to java when the command is unknown`() {
        val names = listOf(appNameOf(null), appNameOf("  "))

        assertEquals(listOf("java", "java"), names)
    }
}
