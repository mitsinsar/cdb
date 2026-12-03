package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

@ChangesWindowState
class CliWindowStateTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `minimises and restores the main window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (minimised, restored) =
            withSearchField(sample, cdbHome) {
                val minimise = runCli(cdbHome, listOf("window", "minimise"))
                val whileMinimised = windowLinesOf(cdbHome).single()
                val restore = runCli(cdbHome, listOf("window", "restore"))
                (minimise to whileMinimised) to (restore to windowLinesOf(cdbHome).single())
            }

        assertEquals(0, minimised.first.statusCode, "Stderr: ${minimised.first.stderr}")
        assertTrue(minimised.second.contains("minimised"), "Windows: ${minimised.second}")
        assertEquals(0, restored.first.statusCode, "Stderr: ${restored.first.stderr}")
        assertFalse(restored.second.contains("minimised"), "Windows: ${restored.second}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `focuses a window when asked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (focus, line) =
            withSearchField(sample, cdbHome) {
                runCli(cdbHome, listOf("window", "focus")) to windowLinesOf(cdbHome).single()
            }

        assertEquals(0, focus.statusCode, "Stderr: ${focus.stderr}")
        assertTrue(line.contains("focused"), "Windows: $line")
    }
}
