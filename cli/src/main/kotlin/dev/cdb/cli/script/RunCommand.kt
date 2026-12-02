package dev.cdb.cli.script

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.DurationText
import dev.cdb.cli.ExitCode
import dev.cdb.cli.step.CapturingEcho
import dev.cdb.cli.step.StepCheck
import dev.cdb.cli.step.StepRunner
import dev.cdb.cli.step.echoThrough
import dev.cdb.protocol.json.toJsonText

internal data class RunSetup(
    val stepTree: () -> CliktCommand,
    val clock: () -> Long,
)

internal class RunCommand(
    private val setup: RunSetup,
) : AppCommand(name = "run") {
    private val fileName by argument(name = "file", help = RunText.FILE_HELP)

    override fun help(context: Context): String = RunText.HELP

    override fun helpEpilog(context: Context): String = RunText.EXAMPLE

    override fun run() {
        val steps = stepsOrExit(readScript(fileName))
        preflightOrExit(steps)
        val runner = ScriptRun(StepRunner(setup.stepTree, setup.clock), setup.clock)
        if (options.json) reportJson(runner.run(steps, jsonMode())) else reportText(runner.run(steps, textMode()))
    }

    private fun stepsOrExit(read: ScriptRead): List<ScriptStep> =
        when (read) {
            is ScriptRead.Read -> read.steps
            is ScriptRead.Unreadable -> exitBeforeRun(ScriptRefusalText.unreadable(fileName, read.reason))
            is ScriptRead.Unsplittable -> exitBeforeRun(ScriptRefusalText.unsplittable(fileName, read))
            ScriptRead.Empty -> exitBeforeRun(ScriptRefusalText.noSteps(fileName))
        }

    private fun preflightOrExit(steps: List<ScriptStep>) {
        val preflight = ScriptPreflight(StepCheck(setup.stepTree)).check(fileName, steps)
        if (preflight is PreflightResult.Refused) exitWith(preflight.failure)
    }

    private fun exitBeforeRun(message: String): Nothing = exitWith(CommandFailure(ExitCode.BAD_USAGE, message))

    private fun textMode(): ScriptRunMode {
        val stepEcho = echoThrough(this)
        return ScriptRunMode(
            app = options.app,
            isJson = false,
            newEcho = { stepEcho },
            beforeStep = { step -> echo(RunText.stepPlace(fileName, step), err = true) },
        )
    }

    private fun jsonMode(): ScriptRunMode {
        val stepErrors = echoThrough(this)
        return ScriptRunMode(
            app = options.app,
            isJson = true,
            newEcho = { CapturingEcho(errorsPassedTo = stepErrors) },
            beforeStep = {},
        )
    }

    private fun reportJson(result: RunResult) {
        echo(runJson(fileName, result).toJsonText())
        if (result.exitCode != ExitCode.DONE.value) throw ProgramResult(result.exitCode)
    }

    private fun reportText(result: RunResult) {
        if (result.exitCode == ExitCode.DONE.value) {
            echo(RunText.ran(result.ran.size, fileName, DurationText.elapsed(result.durationMs)))
            return
        }
        echo(RunText.stopped(fileName, result), err = true)
        throw ProgramResult(result.exitCode)
    }
}
