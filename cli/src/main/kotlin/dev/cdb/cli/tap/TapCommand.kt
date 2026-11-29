package dev.cdb.cli.tap

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.TapText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class TapCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "tap") {
    private val text by argument(help = TapText.TEXT_HELP).optional()
    private val isSubstringMatch by option(
        TAP_FLAGS.selector.contains,
        help = SelectorText.CONTAINS_OPTION_HELP,
    ).flag()
    private val tag by option(TAP_FLAGS.selector.tag, help = TapText.TAG_OPTION_HELP)
    private val point by tapPointOption()
    private val index by option(TAP_FLAGS.selector.index, help = SelectorText.INDEX_OPTION_HELP)
        .int()
        .restrictTo(min = 0)
    private val window by windowOption()

    override fun help(context: Context): String = TapText.HELP

    override fun helpEpilog(context: Context): String = TapText.EXAMPLE

    override fun run() {
        val target = requestedTarget()
        val answer = answerOrExit<CommandResult.Tapped>(runner.run(options.app, Command.Tap(target, window)))
        echo(render(answer.result, target))
    }

    private fun render(
        result: CommandResult.Tapped,
        target: TapTarget,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return tappedText(result, target)
    }

    private fun requestedTarget(): TapTarget =
        when (val choice = chooseTapTarget(ElementSelector(text, isSubstringMatch, tag, index), point, TAP_FLAGS)) {
            is TapTargetChoice.Chosen -> choice.target
            is TapTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }
}
