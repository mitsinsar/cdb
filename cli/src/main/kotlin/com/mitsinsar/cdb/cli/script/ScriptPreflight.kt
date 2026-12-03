package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.StepCheck
import com.mitsinsar.cdb.cli.step.StepCheckResult

internal sealed interface PreflightResult {
    data object Passed : PreflightResult

    data class Refused(
        val failure: CommandFailure,
    ) : PreflightResult
}

internal class ScriptPreflight(
    private val stepCheck: StepCheck,
) {
    fun check(
        fileName: String,
        steps: List<ScriptStep>,
    ): PreflightResult {
        steps.forEach { step ->
            val refusal = refusalOf(fileName, step.line, stepCheck.check(step.words))
            if (refusal != null) return PreflightResult.Refused(refusal)
        }
        return PreflightResult.Passed
    }
}

private fun refusalOf(
    fileName: String,
    line: Int,
    check: StepCheckResult,
): CommandFailure? =
    when (check) {
        is StepCheckResult.Valid -> {
            null
        }

        is StepCheckResult.NotAStep -> {
            badUsage(ScriptRefusalText.notAStep(fileName, line, check.commandName))
        }

        is StepCheckResult.Attaching -> {
            badUsage(ScriptRefusalText.attaching(fileName, line))
        }

        is StepCheckResult.Unusable -> {
            badUsage(ScriptRefusalText.unusable(fileName, line, cliTextOf(check)))
        }

        is StepCheckResult.Broken -> {
            internalError(
                ScriptRefusalText.checkBroke(fileName, line, check.error.stackTraceToString()),
            )
        }
    }

private fun cliTextOf(unusable: StepCheckResult.Unusable): String =
    unusable.tree.getFormattedHelp(unusable.error) ?: unusable.error.message.orEmpty()

private fun badUsage(message: String): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, message)

private fun internalError(message: String): CommandFailure = CommandFailure(ExitCode.AGENT_ERROR, message)
