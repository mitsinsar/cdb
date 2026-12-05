package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.validate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.input.noScrollOption
import com.mitsinsar.cdb.cli.input.targetWaitOption
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.input.targetWaitProgress
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.selector.CONTAINS_FLAG
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MAX_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MIN_MS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal const val LONG_PRESS_NAME = "long-press"
internal val LONG_PRESSED = GestureVerb("Long-pressed", "Long-pressed at")

internal class LongPressCommand(
    private val runner: CommandRunner,
    environment: WaitEnvironment,
) : AppCommand(name = LONG_PRESS_NAME) {
    private val text by argument(help = GestureText.textHelp(LONG_PRESS_NAME, CONTAINS_FLAG)).optional()
    private val targetOptions by TapTargetOptions(LONG_PRESS_NAME)
    private val holdMs by durationOption(
        "--hold",
        GestureText.holdHelp(LONG_PRESS_MIN_MS..LONG_PRESS_MAX_MS, LONG_PRESS_DEFAULT_MS, DurationText.CLI_FORMAT),
        LONG_PRESS_DEFAULT_MS,
    ).validate { millis ->
        if (millis !in LONG_PRESS_MIN_MS..LONG_PRESS_MAX_MS) {
            fail(GestureText.holdOutOfRange(LONG_PRESS_MIN_MS, LONG_PRESS_MAX_MS))
        }
    }
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val isNoScroll by noScrollOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = GestureText.LONG_PRESS_HELP

    override fun helpEpilog(context: Context): String = GestureText.LONG_PRESS_EXAMPLE

    override fun run() {
        val target = tapDraftOrUsageError(targetOptions.choice(text))
        val waitMs = targetWaitOrDefault(requestedWaitMs)
        val longPress =
            draftWith(target) { resolved -> Command.LongPress(resolved, window, holdMs, waitMs, !isNoScroll) }
        val outcome = progress.showWhile(listOf(target), waitMs) { runner.runIfSupported(options.app, longPress) }
        val answer = answerOrExit<CommandResult.LongPressed>(outcome)
        echo(render(answer.result, target))
    }

    private fun render(
        result: CommandResult.LongPressed,
        target: TargetDraft,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return ScrollIntoViewText.withScrolledSteps(
            gestureText(LONG_PRESSED, result.node, target),
            result.scrolledSteps,
        )
    }
}
