package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.GestureText
import dev.cdb.cli.draftWith
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.CONTAINS_FLAG
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.cli.unexpectedResult
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class PointerGestureCommand(
    private val runner: CommandRunner,
    private val kind: PointerGestureKind,
) : AppCommand(name = kind.name) {
    private val text by argument(help = GestureText.textHelp(kind.name, CONTAINS_FLAG)).optional()
    private val targetOptions by TapTargetOptions(kind.name)
    private val window by windowOption()

    override fun help(context: Context): String = kind.help

    override fun helpEpilog(context: Context): String = kind.example

    override fun run() {
        val target = tapDraftOrUsageError(targetOptions.choice(text))
        val draft = draftWith(target) { resolved -> kind.command(resolved, window) }
        val outcome = typedOutcomeOf<CommandResult>(kind.send(runner, options.app, draft))
        val answer = answerOrExit(outcome)
        if (!kind.expectedResult.isInstance(answer.result)) exitWith(unexpectedResult(answer.app))
        echo(render(answer.result, target))
    }

    private fun render(
        result: CommandResult,
        target: TargetDraft,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return gestureText(kind.verb, pointerResultNode(result), target)
    }
}
