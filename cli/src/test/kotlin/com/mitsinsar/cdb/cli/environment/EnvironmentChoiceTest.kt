package com.mitsinsar.cdb.cli.environment

import com.mitsinsar.cdb.cli.mcp.MCP_ENVIRONMENT_NAMES
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val LINUX = "Linux"

class EnvironmentChoiceTest {
    private val nothingGiven = GivenEnvironment.NONE

    @Test
    fun `reads a locale tag`() {
        val choice = choose(nothingGiven.copy(locale = "zh-Hant-TW"))

        assertEquals(chosen(EnvironmentSettings.NONE.copy(locale = "zh-Hant-TW")), choice)
    }

    @Test
    fun `reads an underscore locale as a tag`() {
        val choice = choose(nothingGiven.copy(locale = "de_DE"))

        assertEquals(chosen(EnvironmentSettings.NONE.copy(locale = "de-DE")), choice)
    }

    @Test
    fun `refuses a locale that is not a tag`() {
        val choice = choose(nothingGiven.copy(locale = "german"))

        assertEquals(refused("--locale needs a language tag such as de-DE or pt-BR, not \"german\"."), choice)
    }

    @Test
    fun `refuses a locale with an extension`() {
        val choice = choose(nothingGiven.copy(locale = "ja-JP-u-ca-japanese"))

        val expected =
            "--locale takes a language with an optional script and country, such as de-DE or zh-Hant-TW, " +
                "not \"ja-JP-u-ca-japanese\": extensions and private-use parts cannot be set at launch."
        assertEquals(refused(expected), choice)
    }

    @Test
    fun `refuses a locale with a private-use part`() {
        val choice = choose(nothingGiven.copy(locale = "de-DE-x-test"))

        val expected =
            "--locale takes a language with an optional script and country, such as de-DE or zh-Hant-TW, " +
                "not \"de-DE-x-test\": extensions and private-use parts cannot be set at launch."
        assertEquals(refused(expected), choice)
    }

    @Test
    fun `reads a time zone id`() {
        val choice = choose(nothingGiven.copy(timeZone = "Asia/Tokyo"))

        assertEquals(chosen(EnvironmentSettings.NONE.copy(timeZone = "Asia/Tokyo")), choice)
    }

    @Test
    fun `refuses an offset time zone`() {
        val choice = choose(nothingGiven.copy(timeZone = "+02:00"))

        assertEquals(refused("--time-zone needs a time zone ID such as Europe/Berlin or UTC, not \"+02:00\"."), choice)
    }

    @Test
    fun `reads a whole scale`() {
        val choice = choose(nothingGiven.copy(scale = "3"), osName = MAC_OS)

        assertEquals(chosen(EnvironmentSettings.NONE.copy(scale = "3")), choice)
    }

    @Test
    fun `reads a fractional scale off macOS`() {
        val choice = choose(nothingGiven.copy(scale = "1.25"), osName = LINUX)

        assertEquals(chosen(EnvironmentSettings.NONE.copy(scale = "1.25")), choice)
    }

    @Test
    fun `refuses a fractional scale on macOS`() {
        val choice = choose(nothingGiven.copy(scale = "1.5"), osName = MAC_OS)

        val expected = "macOS draws windows only at whole scales, so --scale 1.5 would be ignored. Use 1, 2, 3 or 4."
        assertEquals(refused(expected), choice)
    }

    @Test
    fun `writes a fractional scale as an mcp parameter value`() {
        val given = GivenEnvironment(locale = null, timeZone = null, scale = "1.5", names = MCP_ENVIRONMENT_NAMES)

        val choice = choose(given, osName = MAC_OS)

        val expected = "macOS draws windows only at whole scales, so \"scale\": 1.5 would be ignored. Use 1, 2, 3 or 4."
        assertEquals(refused(expected), choice)
    }

    @Test
    fun `refuses a scale below one`() {
        val choice = choose(nothingGiven.copy(scale = "0.5"))

        assertEquals(refused("--scale needs a number from 1 to 4, such as 2, not \"0.5\"."), choice)
    }

    @Test
    fun `refuses a scale above four`() {
        val choice = choose(nothingGiven.copy(scale = "5"))

        assertEquals(refused("--scale needs a number from 1 to 4, such as 2, not \"5\"."), choice)
    }

    @Test
    fun `treats system as not set`() {
        val choice = choose(GivenEnvironment("system", "system", "system", CLI_ENVIRONMENT_NAMES))

        assertEquals(chosen(EnvironmentSettings.NONE), choice)
    }

    @Test
    fun `refuses a locale also given as a jvm argument`() {
        val choice = choose(nothingGiven.copy(locale = "de-DE"), jvmArgs = listOf("-Duser.language=fr"))

        val expected = "Give the locale once: --locale, or --jvm-arg -Duser.language=…, not both."
        assertEquals(givenTwice(expected, "-Duser.language=fr"), choice)
    }

    @Test
    fun `refuses a time zone also given as a jvm argument`() {
        val choice = choose(nothingGiven.copy(timeZone = "UTC"), jvmArgs = listOf("-Duser.timezone=Asia/Tokyo"))

        val expected = "Give the time zone once: --time-zone, or --jvm-arg -Duser.timezone=…, not both."
        assertEquals(givenTwice(expected, "-Duser.timezone=Asia/Tokyo"), choice)
    }

    @Test
    fun `refuses a scale also given as a jvm argument`() {
        val choice = choose(nothingGiven.copy(scale = "2"), jvmArgs = listOf("-Dsun.java2d.uiScale=1"))

        val expected = "Give the scale once: --scale, or --jvm-arg -Dsun.java2d.uiScale=…, not both."
        assertEquals(givenTwice(expected, "-Dsun.java2d.uiScale=1"), choice)
    }

    private fun choose(
        given: GivenEnvironment,
        jvmArgs: List<String> = emptyList(),
        osName: String = MAC_OS,
    ): EnvironmentChoice = chooseEnvironment(given, jvmArgs, osName)

    private fun chosen(settings: EnvironmentSettings): EnvironmentChoice = EnvironmentChoice.Chosen(settings)

    private fun refused(message: String): EnvironmentChoice = EnvironmentChoice.Invalid(message)

    private fun givenTwice(
        message: String,
        jvmArg: String,
    ): EnvironmentChoice = EnvironmentChoice.GivenTwice(message, jvmArg)
}
