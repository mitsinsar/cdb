package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.WaitRefusalText
import com.mitsinsar.cdb.cli.WaitText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SHORTEST_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WaitRefusalsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { WaitCommandHarness(home) }

    @Test
    fun `exits two when a selector is given with idle`() {
        val result =
            harness.run(
                listOf("wait", "Saved", "--idle"),
            ) { harness.answered(CommandResult.Waited(WaitOutcome.Idle)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.idleTakesNoSelector(WAIT_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when gone and changes are both given`() {
        val result =
            harness.run(
                listOf("wait", "Saved", "--gone", "--changes"),
            ) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.oneCondition(WAIT_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when neither a selector nor idle is given`() {
        val result = harness.run(listOf("wait")) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.needsOneTarget(WAIT_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when a duration is invalid`() {
        val result =
            harness.run(
                listOf("wait", "Saved", "--timeout", "soon"),
            ) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("\"soon\" is not a duration"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when an index is given with gone`() {
        val result =
            harness.run(
                listOf("wait", "Saved", "--gone", "--index", "1"),
            ) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.goneTakesNoIndex(WAIT_FLAGS)), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Wait>(), harness.sentWaits)
    }

    @Test
    fun `exits two when the poll is shorter than a millisecond`() {
        val result = harness.run(listOf("wait", "Saved", "--poll", "0")) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitText.pollTooShort(SHORTEST_WAIT_POLL_MS)), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Wait>(), harness.sentWaits)
    }
}
