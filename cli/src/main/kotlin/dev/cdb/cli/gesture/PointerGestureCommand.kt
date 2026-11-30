package dev.cdb.cli.gesture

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
import dev.cdb.cli.GestureText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.tap.TAP_FLAGS
import dev.cdb.cli.tap.TapTargetChoice
import dev.cdb.cli.tap.chooseTapTarget
import dev.cdb.cli.tap.tapPointOption
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.cli.unexpectedResult
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class PointerGestureCommand(
    private val runner: CommandRunner,
    private val kind: PointerGestureKind,
) : AppCommand(name = kind.name) {
    private val text by argument(help = GestureText.textHelp(kind.name)).optional()
    private val isSubstringMatch by option(
        TAP_FLAGS.selector.contains,
        help = SelectorText.CONTAINS_OPTION_HELP,
    ).flag()
    private val tag by option(TAP_FLAGS.selector.tag, help = GestureText.tagHelp(kind.name))
    private val point by tapPointOption(GestureText.atHelp(kind.name))
    private val index by option(TAP_FLAGS.selector.index, help = SelectorText.INDEX_OPTION_HELP)
        .int()
        .restrictTo(min = 0)
    private val window by windowOption()

    override fun help(context: Context): String = kind.help

    override fun helpEpilog(context: Context): String = kind.example

    override fun run() {
        val target = requestedTarget()
        val outcome = typedOutcomeOf<CommandResult>(runner.run(options.app, kind.command(target, window)))
        val answer = answerOrExit(outcome)
        val pointed = pointedNodeOf(answer.result) ?: exitWith(unexpectedResult(answer.app))
        echo(render(answer.result, pointed, target))
    }

    private fun render(
        result: CommandResult,
        pointed: PointedNode,
        target: TapTarget,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return gestureText(kind.pastTense, pointed.node, target)
    }

    private fun requestedTarget(): TapTarget =
        when (val choice = chooseTapTarget(ElementSelector(text, isSubstringMatch, tag, index), point, TAP_FLAGS)) {
            is TapTargetChoice.Chosen -> choice.target
            is TapTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }
}
