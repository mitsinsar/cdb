package com.mitsinsar.cdb.cli.environment

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EnvironmentOptionsTest {
    @Test
    fun `sets language and country`() {
        val options = jvmOptionsOf(EnvironmentSettings.NONE.copy(locale = "de-DE"))

        assertEquals(listOf("-Duser.language=de", "-Duser.country=DE"), options)
    }

    @Test
    fun `sets script and variant when the tag has them`() {
        val options = jvmOptionsOf(EnvironmentSettings.NONE.copy(locale = "sr-Latn-RS-1996"))

        val expected = listOf("-Duser.language=sr", "-Duser.country=RS", "-Duser.script=Latn", "-Duser.variant=1996")
        assertEquals(expected, options)
    }

    @Test
    fun `sets the time zone`() {
        val options = jvmOptionsOf(EnvironmentSettings.NONE.copy(timeZone = "Asia/Tokyo"))

        assertEquals(listOf("-Duser.timezone=Asia/Tokyo"), options)
    }

    @Test
    fun `sets the scale`() {
        val options = jvmOptionsOf(EnvironmentSettings.NONE.copy(scale = "3"))

        assertEquals(listOf("-Dsun.java2d.uiScale=3"), options)
    }

    @Test
    fun `sets nothing when nothing is chosen`() {
        assertEquals(emptyList<String>(), jvmOptionsOf(EnvironmentSettings.NONE))
    }
}
