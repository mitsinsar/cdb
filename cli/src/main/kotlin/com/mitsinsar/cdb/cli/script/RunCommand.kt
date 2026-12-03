package com.mitsinsar.cdb.cli.script

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.CapturingEcho
import com.mitsinsar.cdb.cli.step.StepCheck
import com.mitsinsar.cdb.cli.step.StepEcho
import com.mitsinsar.cdb.cli.step.StepRunner
import com.mitsinsar.cdb.cli.step.echoThrough
import com.mitsinsar.cdb.protocol.json.toJsonText

private const val NAME_VALUE_METAVAR = "NAME=VALUE"
private const val NAME_METAVAR = "NAME"

internal data class RunSetup(
    val stepTree: () -> CliktCommand,
    val clock: () -> Long,
    val environment: (String) -> String?,
)

internal class RunCommand(
    private val setup: RunSetup,
) : AppCommand(name = "run") {
    private val fileName by argument(name = "file", help = RunText.FILE_HELP)
    private val vars by option(VAR_FLAG, help = VariableText.VAR_HELP, metavar = NAME_VALUE_METAVAR).multiple()
    private val secretNames by option(SECRET_FLAG, help = VariableText.SECRET_HELP, metavar = NAME_METAVAR).multiple()

    override fun help(context: Context): String = RunText.HELP

    override fun helpEpilog(context: Context): String = RunText.EXAMPLE

    override fun run() {
        val values = valuesOrExit(chooseFlagValues(FlagValues(vars, secretNames), setup.environment))
        val redaction = SecretRedaction(values.secrets)
        val steps = stepsOrExit(readScript(fileName, values)).map { step -> redaction.redactLabel(step) }
        preflightOrExit(steps, redaction)
        val runner = ScriptRun(StepRunner(setup.stepTree, setup.clock), setup.clock)
        if (options.json) {
            reportJson(runner.run(steps, jsonMode(options.app, echoThrough(this), redaction)))
            return
        }
        reportText(runner.run(steps, textMode(redaction)), redaction)
    }

    private fun valuesOrExit(choice: ValuesChoice): ScriptValues =
        when (choice) {
            is ValuesChoice.Chosen -> choice.values
            is ValuesChoice.Refused -> exitBeforeRun(choice.message)
        }

    private fun stepsOrExit(read: ScriptRead): List<ScriptStep> =
        when (read) {
            is ScriptRead.Read -> read.steps
            is ScriptRead.Unreadable -> exitBeforeRun(ScriptRefusalText.unreadable(fileName, read.reason))
            is ScriptRead.Unsplittable -> exitBeforeRun(ScriptRefusalText.unsplittable(fileName, read))
            is ScriptRead.Missing -> exitBeforeRun(VariableText.missing(RunText.place(fileName, read.line), read.name))
            ScriptRead.Empty -> exitBeforeRun(ScriptRefusalText.noSteps(fileName))
        }

    private fun preflightOrExit(
        steps: List<ScriptStep>,
        redaction: SecretRedaction,
    ) {
        val preflight = ScriptPreflight(StepCheck(setup.stepTree)).check(fileName, steps)
        if (preflight !is PreflightResult.Refused) return
        exitWith(preflight.failure.copy(message = redaction.redact(preflight.failure.message)))
    }

    private fun exitBeforeRun(message: String): Nothing = exitWith(CommandFailure(ExitCode.BAD_USAGE, message))

    private fun textMode(redaction: SecretRedaction): ScriptRunMode {
        val stepEcho = RedactingEcho(echoThrough(this), redaction)
        return ScriptRunMode(
            app = options.app,
            isJson = false,
            newEcho = { stepEcho },
            beforeStep = { step -> echo(RunText.stepPlace(fileName, step), err = true) },
        )
    }

    private fun reportJson(result: RunResult) {
        echo(runJson(fileName, result).toJsonText())
        if (result.exitCode != ExitCode.DONE.value) throw ProgramResult(result.exitCode)
    }

    private fun reportText(
        result: RunResult,
        redaction: SecretRedaction,
    ) {
        if (result.exitCode == ExitCode.DONE.value) {
            echo(RunText.ran(result.ran.size, fileName, DurationText.elapsed(result.durationMs)))
            return
        }
        echo(redaction.redact(RunText.stopped(fileName, result)), err = true)
        throw ProgramResult(result.exitCode)
    }
}

private fun jsonMode(
    app: String?,
    stepErrors: StepEcho,
    redaction: SecretRedaction,
): ScriptRunMode =
    ScriptRunMode(
        app = app,
        isJson = true,
        newEcho = { RedactingEcho(CapturingEcho(errorsPassedTo = stepErrors), redaction) },
        beforeStep = {},
    )
