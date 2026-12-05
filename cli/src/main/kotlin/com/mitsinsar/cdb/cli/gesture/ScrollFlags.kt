package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ScrollText
import com.mitsinsar.cdb.cli.ScrollToText
import com.mitsinsar.cdb.cli.input.TARGET_WAIT_FLAG
import com.mitsinsar.cdb.cli.input.TargetFlags
import com.mitsinsar.cdb.cli.input.TargetWaitNames
import com.mitsinsar.cdb.cli.selector.CONTAINS_FLAG
import com.mitsinsar.cdb.cli.selector.INDEX_FLAG
import com.mitsinsar.cdb.cli.selector.REGEX_FLAG
import com.mitsinsar.cdb.cli.selector.ROLE_FLAG
import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal data class ScrollFlagNames(
    val until: SelectorNames,
    val to: SelectorNames,
    val direction: String,
    val container: SelectorNames,
    val at: String,
    val steps: String,
    val maxSteps: String,
    val timeout: String,
)

internal val SCROLL_FLAGS =
    ScrollFlagNames(
        until = SelectorNames("--until", "--until-tag", CONTAINS_FLAG, INDEX_FLAG, ROLE_FLAG, REGEX_FLAG),
        to = SelectorNames("--to", "--to-tag", "--to-contains", "--to-index", "--to-role", "--to-regex"),
        direction = ScrollToText.DIRECTION_NAME,
        container = SelectorNames("--in", "--in-tag", "--in-contains", "--in-index", "--in-role", "--in-regex"),
        at = TAP_FLAGS.at,
        steps = "--steps",
        maxSteps = "--max-steps",
        timeout = "--timeout",
    )

internal val IN_FLAGS =
    TargetFlags(
        SCROLL_FLAGS.container,
        ScrollText.inHelp(SCROLL_FLAGS.container.contains),
        ScrollText.IN_TAG_OPTION_HELP,
        ScrollText.IN_INDEX_OPTION_HELP,
        "--in-mark",
        ScrollText.IN_MARK_OPTION_HELP,
    )

internal val SCROLL_TO_FLAGS =
    TargetFlags(
        SCROLL_FLAGS.to,
        ScrollToText.help(SCROLL_FLAGS.to.contains),
        ScrollToText.TAG_OPTION_HELP,
        ScrollToText.INDEX_OPTION_HELP,
        "--to-mark",
        ScrollToText.MARK_OPTION_HELP,
    )

internal val SCROLL_WAIT_FLAGS =
    TargetWaitNames(TARGET_WAIT_FLAG, IN_FLAGS.targetNames, listOf(SCROLL_TO_FLAGS.targetNames))

internal val DEFAULT_SCROLL_DIRECTION = ScrollDirection.DOWN

internal data class ScrollLimits(
    val steps: Int?,
    val maxSteps: Int?,
    val timeoutMs: Long?,
)

internal data class ScrollFlags(
    val direction: ScrollDirection?,
    val until: TapTarget?,
    val window: WindowSelector?,
    val limits: ScrollLimits,
)

internal sealed interface ScrollChoice {
    data class Steps(
        val scroll: Command.Scroll,
    ) : ScrollChoice

    data class Until(
        val scrollUntil: Command.ScrollUntil,
    ) : ScrollChoice

    data class Invalid(
        val problem: String,
    ) : ScrollChoice
}

internal fun chooseScroll(
    flags: ScrollFlags,
    names: ScrollFlagNames,
): ScrollChoice {
    val until = flags.until ?: return stepsChoice(flags, names)
    if (flags.limits.steps != null) return ScrollChoice.Invalid(ScrollText.stepsWithUntil(names.steps, names.until))
    return ScrollChoice.Until(scrollUntil(until, flags))
}

internal fun scrollDirectionName(direction: ScrollDirection): String = direction.name.lowercase()

private fun stepsChoice(
    flags: ScrollFlags,
    names: ScrollFlagNames,
): ScrollChoice {
    if (flags.limits.maxSteps != null) return ScrollChoice.Invalid(ScrollText.needsUntil(names.maxSteps, names.until))
    if (flags.limits.timeoutMs != null) return ScrollChoice.Invalid(ScrollText.needsUntil(names.timeout, names.until))
    val steps = flags.limits.steps ?: SCROLL_DEFAULT_STEPS
    return ScrollChoice.Steps(Command.Scroll(container = null, flags.window, directionOf(flags), steps))
}

private fun scrollUntil(
    until: TapTarget,
    flags: ScrollFlags,
): Command.ScrollUntil =
    Command.ScrollUntil(
        until,
        container = null,
        flags.window,
        directionOf(flags),
        flags.limits.maxSteps ?: SCROLL_UNTIL_DEFAULT_MAX_STEPS,
        flags.limits.timeoutMs ?: SCROLL_UNTIL_DEFAULT_TIMEOUT_MS,
    )

private fun directionOf(flags: ScrollFlags): ScrollDirection = flags.direction ?: DEFAULT_SCROLL_DIRECTION
