package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.validate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.DragText
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.draftWithBoth
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.input.InputTargetOptions
import com.mitsinsar.cdb.cli.input.TargetFlags
import com.mitsinsar.cdb.cli.input.draftOrUsageError
import com.mitsinsar.cdb.cli.input.noScrollOption
import com.mitsinsar.cdb.cli.input.targetWaitOption
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.input.targetWaitProgress
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.selector.CONTAINS_FLAG
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_VIA_POINTS
import com.mitsinsar.cdb.protocol.request.DRAG_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Point

internal const val DRAG_NAME = "drag"
internal const val DRAG_TO_VERB = "drag to"
private val TO_FLAGS =
    TargetFlags(
        DRAG_END_FLAGS.selector,
        DragText.toHelp(DRAG_END_FLAGS.selector.contains),
        DragText.TO_TAG_OPTION_HELP,
        DragText.TO_INDEX_OPTION_HELP,
        TO_MARK_FLAG,
        GestureText.markHelp(DRAG_TO_VERB),
    )

internal class DragCommand(
    private val runner: CommandRunner,
    environment: WaitEnvironment,
) : AppCommand(name = DRAG_NAME) {
    private val text by argument(help = GestureText.textHelp(DRAG_NAME, CONTAINS_FLAG)).optional()
    private val fromOptions by TapTargetOptions(DRAG_NAME)
    private val toOptions by InputTargetOptions(TO_FLAGS)
    private val toPoint by tapPointOption(DRAG_END_FLAGS.at, GestureText.atHelp(DRAG_TO_VERB))
    private val via by tapPointOption(VIA_FLAG, DragText.viaHelp(DRAG_MAX_VIA_POINTS)).multiple()
    private val steps by stepsOption(
        DRAG_STEPS_FLAG,
        DragText.stepsHelp(DRAG_MIN_STEPS, DRAG_MAX_STEPS, DRAG_DEFAULT_STEPS),
        DRAG_MIN_STEPS..DRAG_MAX_STEPS,
    ).default(DRAG_DEFAULT_STEPS)
    private val durationMs by durationOption(
        "--duration",
        DragText.durationHelp(DRAG_DEFAULT_DURATION_MS, DRAG_MAX_DURATION_MS, DurationText.CLI_FORMAT),
        DRAG_DEFAULT_DURATION_MS,
    ).validate { millis -> if (millis > DRAG_MAX_DURATION_MS) fail(DragText.durationTooLong(DRAG_MAX_DURATION_MS)) }
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val isNoScroll by noScrollOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = DragText.HELP

    override fun helpEpilog(context: Context): String = DragText.EXAMPLE

    override fun run() {
        checkPath()
        val ends = DragEnds(requestedFrom(), requestedTo())
        val waitMs = targetWaitOrDefault(requestedWaitMs)
        val drag = draftWithBoth(ends.from, ends.to) { from, to -> dragBetween(from, to, waitMs) }
        val outcome =
            progress.showWhile(
                listOf(ends.from, ends.to),
                waitMs,
            ) { runner.runIfSupported(options.app, drag) }
        val answer = answerOrExit<CommandResult.Dragged>(outcome)
        echo(render(answer.result, ends))
    }

    private fun dragBetween(
        from: TapTarget,
        to: TapTarget,
        waitMs: Long,
    ): Command.Drag {
        val path = via.map { point -> Point(point.x, point.y) }
        return Command.Drag(from, to, window, steps, durationMs, path, waitMs, !isNoScroll)
    }

    private fun render(
        result: CommandResult.Dragged,
        ends: DragEnds,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return draggedText(result, ends)
    }

    private fun checkPath() {
        val problem = dragPathProblem(DragPathCount(steps, via.size), DRAG_PATH_FLAGS) ?: return
        throw UsageError(problem).apply { context = currentContext }
    }

    private fun requestedFrom(): TargetDraft = tapDraftOrUsageError(fromOptions.choice(text))

    private fun requestedTo(): TargetDraft {
        val element = draftOrUsageError(toOptions.choice())
        return tapDraftOrUsageError(chooseDragEnd(DragEndFlags(element, toPoint), DRAG_END_FLAGS))
    }
}
