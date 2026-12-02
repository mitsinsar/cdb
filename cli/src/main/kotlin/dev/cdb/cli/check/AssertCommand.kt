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
import dev.cdb.cli.draftWith
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.tapDraftOrUsageError
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class AssertCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "assert") {
    private val text by argument(help = AssertText.textHelp(TAP_FLAGS.selector.contains)).optional()
    private val targetOptions by
        ElementTargetOptions(AssertText.TAG_HELP, AssertText.INDEX_OPTION_HELP, AssertText.MARK_HELP)
    private val checkOptions by CheckOptions()
    private val isGone by option(CHECK_FLAGS.gone, help = AssertText.GONE_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = AssertText.HELP

    override fun helpEpilog(context: Context): String = AssertText.EXAMPLE

    override fun run() {
        val target = tapDraftOrUsageError(targetOptions.draftChoice(text))
        val check = requestedCheck()
        val draft = draftWith(target) { resolved -> Command.Assert(resolved, check, window) }
        val answer = answerOrExit<CommandResult.Asserted>(runner.runIfSupported(options.app, draft))
        if (options.json) {
            echo(CommandResultCodec.encode(answer.result))
            return
        }
        echo(assertedText(target, check, answer.result))
    }

    private fun requestedCheck(): ElementCheck =
        when (val choice = chooseAssertCheck(checkFlagValues(), targetOptions.isIndexGiven, ASSERT_FLAGS)) {
            is CheckChoice.Chosen -> choice.check
            is CheckChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun checkFlagValues(): CheckFlagValues = checkOptions.values().copy(isGone = isGone)
}
