package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.input.noScrollOption
import com.mitsinsar.cdb.cli.input.targetWaitOption
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.input.targetWaitProgress
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.selector.CONTAINS_FLAG
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.cli.unexpectedResult
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal class PointerGestureCommand(
    private val runner: CommandRunner,
    private val kind: PointerGestureKind,
    environment: WaitEnvironment,
) : AppCommand(name = kind.name) {
    private val text by argument(help = GestureText.textHelp(kind.name, CONTAINS_FLAG)).optional()
    private val targetOptions by TapTargetOptions(kind.name)
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val isNoScroll by noScrollOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = kind.help

    override fun helpEpilog(context: Context): String = kind.example

    override fun run() {
        val target = tapDraftOrUsageError(targetOptions.choice(text))
        val waitMs = targetWaitOrDefault(requestedWaitMs)
        val draft =
            draftWith(target) { resolved -> kind.command(PointerGestureAim(resolved, window, waitMs, !isNoScroll)) }
        val sent = progress.showWhile(listOf(target), waitMs) { kind.send(runner, options.app, draft) }
        val outcome = typedOutcomeOf<CommandResult>(sent)
        val answer = answerOrExit(outcome)
        if (!kind.expectedResult.isInstance(answer.result)) exitWith(unexpectedResult(answer.app))
        echo(render(answer.result, target))
    }

    private fun render(
        result: CommandResult,
        target: TargetDraft,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        val text = gestureText(kind.verb, pointerResultNode(result), target)
        return ScrollIntoViewText.withScrolledSteps(text, pointerScrolledSteps(result))
    }
}
