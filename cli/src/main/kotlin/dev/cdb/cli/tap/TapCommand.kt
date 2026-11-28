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
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class TapCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "tap") {
    private val text by argument(help = TapText.TEXT_HELP).optional()
    private val isSubstringMatch by option("--contains", help = TapText.CONTAINS_OPTION_HELP).flag()
    private val tag by option("--tag", help = TapText.TAG_OPTION_HELP)
    private val point by tapPointOption()
    private val index by option("--index", help = TapText.INDEX_OPTION_HELP).int().restrictTo(min = 0)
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

    private fun requestedTarget(): TapTarget {
        val targets = listOfNotNull(textTarget(), tagTarget(), point)
        val problem = usageProblemOf(targets)
        if (problem != null) throw UsageError(problem).apply { context = currentContext }
        return targets.single()
    }

    private fun usageProblemOf(targets: List<TapTarget>): String? {
        val target = targets.singleOrNull() ?: return TapText.NEEDS_ONE_TARGET
        if (isSubstringMatch && target !is TapTarget.ByText) return TapText.CONTAINS_NEEDS_TEXT
        if (index != null && target is TapTarget.At) return TapText.INDEX_NEEDS_AN_ELEMENT
        return null
    }

    private fun textTarget(): TapTarget? = text?.let { value -> TapTarget.ByText(value, textMatch(), index) }

    private fun tagTarget(): TapTarget? = tag?.let { value -> TapTarget.ByTag(value, index) }

    private fun textMatch(): TextMatch = if (isSubstringMatch) TextMatch.CONTAINS else TextMatch.EXACT
}
