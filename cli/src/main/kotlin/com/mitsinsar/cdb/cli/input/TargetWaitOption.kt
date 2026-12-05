package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.OptionDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.cli.duration.optionalDurationOption
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TARGET_WAIT_MAX_MS

internal const val TARGET_WAIT_FLAG = "--wait"
internal const val NO_SCROLL_FLAG = "--no-scroll"

internal fun ParameterHolder.targetWaitOption(): OptionDelegate<Long?> =
    optionalDurationOption(TARGET_WAIT_FLAG, TargetWaitText.help(DEFAULT_TARGET_WAIT_MS)).validate { millis ->
        if (millis > TARGET_WAIT_MAX_MS) fail(TargetWaitText.tooLong(TARGET_WAIT_FLAG, TARGET_WAIT_MAX_MS))
    }

internal fun ParameterHolder.noScrollOption(): OptionDelegate<Boolean> =
    option(NO_SCROLL_FLAG, help = ScrollIntoViewText.NO_SCROLL_HELP).flag()

internal fun targetWaitOrDefault(requestedMs: Long?): Long = requestedMs ?: DEFAULT_TARGET_WAIT_MS

internal fun CliktCommand.targetWaitOrUsageError(
    requestedMs: Long?,
    target: TargetDraft?,
    names: InputTargetNames,
): Long =
    when (val choice = chooseTargetWait(requestedMs, target, TargetWaitNames(TARGET_WAIT_FLAG, names))) {
        is TargetWaitChoice.Chosen -> choice.waitMs
        is TargetWaitChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }

internal fun asksToWait(requestedMs: Long?): Boolean = requestedMs != null && requestedMs > NO_TARGET_WAIT_MS
