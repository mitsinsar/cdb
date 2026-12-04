package com.mitsinsar.cdb.cli.script

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.cdbCommand
import com.mitsinsar.cdb.cli.step.BrokenValidatorCommand
import com.mitsinsar.cdb.cli.step.StepCheck
import com.mitsinsar.cdb.client.allAliveAppDirectory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val FILE_NAME = "login.cdb"

class ScriptPreflightTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `passes a script whose steps are all valid`() {
        val result = preflight("launch --jar demo.jar --name Demo", "wait \"Sign in\"", "type secret --into Email")

        assertEquals(PreflightResult.Passed, result)
    }

    @Test
    fun `stops at the first unusable step with its line`() {
        val result = preflight("tap Save", "tap --att 1,2", "key")

        val message = refusalOf(result).message
        assertTrue(message.startsWith("login.cdb:2: Usage: cdb tap [<options>] [<text>]"), message)
        assertTrue(
            message.endsWith("Error: no such option --att. (Possible options: --at, --wait, --tag, -a, --app)"),
            message,
        )
    }

    @Test
    fun `refuses a nested shell with its line`() {
        val result = preflight("tap Save", "shell -a Demo")

        val expected = CommandFailure(ExitCode.BAD_USAGE, "login.cdb:2: shell cannot run as a step of a script.")
        assertEquals(expected, refusalOf(result))
    }

    @Test
    fun `refuses inspect with its line`() {
        val result = preflight("tap Save", "inspect -a Demo")

        val expected = CommandFailure(ExitCode.BAD_USAGE, "login.cdb:2: inspect cannot run as a step of a script.")
        assertEquals(expected, refusalOf(result))
    }

    @Test
    fun `refuses a launch that stays attached with its line`() {
        val result = preflight("launch --jar demo.jar --attach")

        val refusal = refusalOf(result)
        assertEquals(ExitCode.BAD_USAGE, refusal.exitCode)
        assertTrue(
            refusal.message.startsWith("login.cdb:1: launch --attach hands the terminal to the app"),
            refusal.message,
        )
    }

    @Test
    fun `reports an internal error when checking a step throws`() {
        val steps = stepsOf("broken --count 3")
        val preflight = ScriptPreflight(StepCheck { CdbCommand().subcommands(BrokenValidatorCommand()) })

        val refusal = refusalOf(preflight.check(FILE_NAME, steps))

        assertEquals(ExitCode.AGENT_ERROR, refusal.exitCode)
        assertTrue(refusal.message.contains("the validator broke on 3"), refusal.message)
    }

    private fun preflight(vararg lines: String): PreflightResult =
        ScriptPreflight(StepCheck(::stepTree)).check(FILE_NAME, stepsOf(*lines))

    private fun stepTree(): CliktCommand = cdbCommand(allAliveAppDirectory(home))

    private fun stepsOf(vararg lines: String): List<ScriptStep> =
        assertInstanceOf(ScriptRead.Read::class.java, splitScript(lines.toList(), NO_SCRIPT_VALUES)).steps

    private fun refusalOf(result: PreflightResult): CommandFailure =
        assertInstanceOf(PreflightResult.Refused::class.java, result).failure
}
