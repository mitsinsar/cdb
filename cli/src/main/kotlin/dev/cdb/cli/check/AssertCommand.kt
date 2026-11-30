package dev.cdb.cli.check

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppCommand
import dev.cdb.cli.AssertText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.tapTargetOrUsageError
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class AssertCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "assert") {
    private val text by argument(help = AssertText.textHelp(TAP_FLAGS.selector.contains)).optional()
    private val targetOptions by ElementTargetOptions(AssertText.TAG_HELP, AssertText.INDEX_OPTION_HELP)
    private val checkOptions by CheckOptions()
    private val isGone by option(CHECK_FLAGS.gone, help = AssertText.GONE_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = AssertText.HELP

    override fun helpEpilog(context: Context): String = AssertText.EXAMPLE

    override fun run() {
        val target = tapTargetOrUsageError(targetOptions.choice(text))
        val assertion = Command.Assert(target, requestedCheck(), window)
        checkGoneTakesNoIndex(assertion.check)
        val outcome = runner.runIfSupported(options.app, assertion)
        val answer = answerOrExit<CommandResult.Asserted>(outcome)
        if (options.json) {
            echo(CommandResultCodec.encode(answer.result))
            return
        }
        echo(assertedText(assertion, answer.result))
    }

    private fun checkGoneTakesNoIndex(check: ElementCheck) {
        if (check != ElementCheck.Gone || !targetOptions.isIndexGiven) return
        throw UsageError(CheckRefusalText.goneTakesNoIndex(CHECK_FLAGS)).apply { context = currentContext }
    }

    private fun requestedCheck(): ElementCheck =
        when (val choice = chooseCheck(checkOptions.values().copy(isGone = isGone), CHECK_FLAGS)) {
            is CheckChoice.Chosen -> choice.check
            is CheckChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }
}
