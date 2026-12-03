package com.mitsinsar.cdb.cli.script

import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.int
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.CapturingEcho
import com.mitsinsar.cdb.cli.step.StepRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

private const val STEP_DURATION_MS = 10L

private data class StepCall(
    val app: String?,
    val exitCode: Int,
)

private class ExitingCommand(
    private val calls: MutableList<StepCall>,
) : AppCommand(name = "exit-with") {
    private val exitCode by argument().int()

    override fun run() {
        calls += StepCall(options.app, exitCode)
        if (exitCode != ExitCode.DONE.value) throw ProgramResult(exitCode)
    }
}

class ScriptRunTest {
    private val calls = mutableListOf<StepCall>()
    private val placed = mutableListOf<Int>()
    private var nowMs = 0L

    @Test
    fun `runs every step in order`() {
        val result = run("exit-with 0", "", "exit-with 0", "exit-with 0")

        assertEquals(listOf(1, 3, 4), result.ran.map { ran -> ran.step.line })
        assertEquals(listOf(1, 3, 4), placed)
        assertEquals(RunResult(3, result.ran, ExitCode.DONE.value, STEP_DURATION_MS * 7), result)
    }

    @Test
    fun `stops at the first failing step`() {
        val result = run("exit-with 0", "exit-with 1", "exit-with 0")

        assertEquals(listOf(1, 2), result.ran.map { ran -> ran.step.line })
        assertEquals(2, calls.size)
        assertEquals(3, result.stepCount)
    }

    @Test
    fun `returns the exit code of the failing step`() {
        val result = run("exit-with 0", "exit-with 3")

        assertEquals(ExitCode.NO_APP.value, result.exitCode)
    }

    @Test
    fun `passes the app to every step`() {
        run("exit-with 0", "exit-with 0", "-a Mail exit-with 0", app = "Demo")

        assertEquals(listOf("Demo", "Demo", "Mail"), calls.map { call -> call.app })
    }

    private fun run(
        vararg lines: String,
        app: String? = null,
    ): RunResult {
        val steps = assertInstanceOf(ScriptRead.Read::class.java, splitScript(lines.toList(), NO_SCRIPT_VALUES)).steps
        val runner = StepRunner({ CdbCommand().subcommands(ExitingCommand(calls)) }, ::advanceClock)
        val mode = ScriptRunMode(app, isJson = false, newEcho = { CapturingEcho() }, beforeStep = ::place)
        return ScriptRun(runner, ::advanceClock).run(steps, mode)
    }

    private fun place(step: ScriptStep) {
        placed += step.line
    }

    private fun advanceClock(): Long {
        val current = nowMs
        nowMs += STEP_DURATION_MS
        return current
    }
}
