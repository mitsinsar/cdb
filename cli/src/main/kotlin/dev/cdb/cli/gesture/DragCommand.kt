package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.validate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.DragText
import dev.cdb.cli.DurationText
import dev.cdb.cli.GestureText
import dev.cdb.cli.draftWithBoth
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.input.InputTargetOptions
import dev.cdb.cli.input.TargetFlags
import dev.cdb.cli.input.targetOrUsageError
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.CONTAINS_FLAG
import dev.cdb.cli.selector.markOption
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import dev.cdb.protocol.request.DRAG_DEFAULT_STEPS
import dev.cdb.protocol.request.DRAG_MAX_DURATION_MS
import dev.cdb.protocol.request.DRAG_MAX_STEPS
import dev.cdb.protocol.request.DRAG_MIN_STEPS
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal const val DRAG_NAME = "drag"
internal const val DRAG_TO_VERB = "drag to"
private val TO_FLAGS =
    TargetFlags(
        DRAG_END_FLAGS.selector,
        DragText.toHelp(DRAG_END_FLAGS.selector.contains),
        DragText.TO_TAG_OPTION_HELP,
        DragText.TO_INDEX_OPTION_HELP,
    )

internal class DragCommand(
    private val runner: CommandRunner,
) : AppCommand(name = DRAG_NAME) {
    private val text by argument(help = GestureText.textHelp(DRAG_NAME, CONTAINS_FLAG)).optional()
    private val fromOptions by TapTargetOptions(DRAG_NAME)
    private val toOptions by InputTargetOptions(TO_FLAGS)
    private val toPoint by tapPointOption(DRAG_END_FLAGS.at, GestureText.atHelp(DRAG_TO_VERB))
    private val toMark by markOption(TO_MARK_FLAG, GestureText.markHelp(DRAG_TO_VERB))
    private val steps by stepsOption(
        "--steps",
        DragText.stepsHelp(DRAG_MIN_STEPS, DRAG_MAX_STEPS, DRAG_DEFAULT_STEPS),
        DRAG_MIN_STEPS..DRAG_MAX_STEPS,
    ).default(DRAG_DEFAULT_STEPS)
    private val durationMs by durationOption(
        "--duration",
        DragText.durationHelp(DRAG_DEFAULT_DURATION_MS, DRAG_MAX_DURATION_MS, DurationText.CLI_FORMAT),
        DRAG_DEFAULT_DURATION_MS,
    ).validate { millis -> if (millis > DRAG_MAX_DURATION_MS) fail(DragText.durationTooLong(DRAG_MAX_DURATION_MS)) }
    private val window by windowOption()

    override fun help(context: Context): String = DragText.HELP

    override fun helpEpilog(context: Context): String = DragText.EXAMPLE

    override fun run() {
        val ends = DragEnds(requestedFrom(), requestedTo())
        val drag = draftWithBoth(ends.from, ends.to) { from, to -> Command.Drag(from, to, window, steps, durationMs) }
        val answer = answerOrExit<CommandResult.Dragged>(runner.runIfSupported(options.app, drag))
        echo(render(answer.result, ends))
    }

    private fun render(
        result: CommandResult.Dragged,
        ends: DragEnds,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return draggedText(result, ends)
    }

    private fun requestedFrom(): TargetDraft = tapDraftOrUsageError(fromOptions.choice(text))

    private fun requestedTo(): TargetDraft {
        val element = targetOrUsageError(toOptions.choice())?.let(TargetDraft::Given)
        return tapDraftOrUsageError(chooseDragEnd(DragEndFlags(element, toPoint, toMark), DRAG_END_FLAGS))
    }
}
