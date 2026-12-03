package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

class CliStateTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists every state the sample registers`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withHookedSample(sample, cdbHome) { runCli(cdbHome, listOf("state")) }

        val names =
            result.stdout
                .lines()
                .filter(String::isNotBlank)
                .map { line -> line.substringBefore(" ") }
        assertEquals(listOf(0, listOf("counter", "dialogOpen", "lastLink")), listOf(result.statusCode, names))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `prints the counter before and after a tap`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val values =
            withHookedSample(sample, cdbHome) {
                val before = runCli(cdbHome, listOf("state", "counter")).stdout
                runCli(cdbHome, listOf("tap", "Increment"))
                runCli(cdbHome, listOf("wait", "Count: 1"))
                listOf(before, runCli(cdbHome, listOf("state", "counter")).stdout)
            }

        assertEquals(listOf("0\n", "1\n"), values)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits one with the closest name for a misspelled state`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withHookedSample(sample, cdbHome) { runCli(cdbHome, listOf("state", "countr")) }

        assertEquals(1, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue("Closest: \"counter\"" in result.stderr, "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports a reader that throws and still prints the other states`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val launch = SampleLaunch(sample, cdbHome, brokenHooks)
        val result = withHookedSample(launch) { runCli(cdbHome, listOf("state")) }

        assertEquals(1, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("counter "), "Stdout: ${result.stdout}")
        assertTrue("its reader threw $BROKEN_HOOK_MESSAGE." in result.stderr, "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `says the app registers no state when it has no hooks`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val launch = SampleLaunch(sample, cdbHome, noHooks)
        val result = withHookedSample(launch) { runCli(cdbHome, listOf("state", "--json")) }

        assertEquals(listOf(0, """{"states":[],"hasHooks":true}"""), listOf(result.statusCode, result.stdout.trim()))
        assertTrue("registers no state." in result.stderr, "Stderr: ${result.stderr}")
    }
}
