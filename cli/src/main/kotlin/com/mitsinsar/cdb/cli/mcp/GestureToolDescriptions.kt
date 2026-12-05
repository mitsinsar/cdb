package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.DragText
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.ScrollText
import com.mitsinsar.cdb.cli.ScrollToText
import com.mitsinsar.cdb.cli.gesture.DRAG_NAME
import com.mitsinsar.cdb.cli.gesture.DRAG_TO_VERB
import com.mitsinsar.cdb.cli.gesture.LONG_PRESS_NAME
import com.mitsinsar.cdb.cli.gesture.PointerGestureKind
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_VIA_POINTS
import com.mitsinsar.cdb.protocol.request.DRAG_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MAX_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MIN_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MIN_STEPS

internal fun pointerGestureParameters(kind: PointerGestureKind): Map<String, String> = targetParameters(kind.name)

private fun targetParameters(verb: String): Map<String, String> =
    appParameters + selectorParameters + targetWaitParameters + noScrollParameters +
        mapOf(
            ParameterName.TEXT to GestureText.textHelp(verb, ParameterName.CONTAINS),
            ParameterName.TAG to GestureText.tagHelp(verb),
            ParameterName.AT to McpToolText.pointHelp(GestureText.atMeaning(verb)),
            ParameterName.MARK to McpMarkText.markParameterHelp(verb),
        )

internal fun longPressParameters(): Map<String, String> =
    targetParameters(LONG_PRESS_NAME) +
        mapOf(
            ParameterName.HOLD_MS to
                GestureText.holdHelp(
                    LONG_PRESS_MIN_MS..LONG_PRESS_MAX_MS,
                    LONG_PRESS_DEFAULT_MS,
                    McpToolText.MILLISECONDS,
                ),
        )

internal fun scrollParameters(): Map<String, String> =
    appParameters + scrollWaitParameters() +
        mapOf(
            ParameterName.DIRECTION to ScrollText.DIRECTION_HELP,
            ParameterName.IN to ScrollText.inHelp(ParameterName.IN_CONTAINS),
            ParameterName.IN_CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
            ParameterName.IN_TAG to ScrollText.IN_TAG_OPTION_HELP,
            ParameterName.IN_INDEX to ScrollText.IN_INDEX_OPTION_HELP,
            ParameterName.IN_ROLE to SelectorText.ROLE_OPTION_HELP,
            ParameterName.IN_REGEX to SelectorText.REGEX_OPTION_HELP,
            ParameterName.IN_MARK to McpMarkText.markParameterHelp("scroll inside"),
            ParameterName.AT to McpToolText.pointHelp(GestureText.atMeaning("scroll at")),
            ParameterName.STEPS to ScrollText.stepsHelp(SCROLL_MIN_STEPS, SCROLL_MAX_STEPS, SCROLL_DEFAULT_STEPS),
            ParameterName.UNTIL to ScrollText.untilHelp(ParameterName.CONTAINS),
            ParameterName.UNTIL_TAG to ScrollText.UNTIL_TAG_OPTION_HELP,
            ParameterName.CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
            ParameterName.ROLE to SelectorText.ROLE_OPTION_HELP,
            ParameterName.REGEX to SelectorText.REGEX_OPTION_HELP,
            ParameterName.TO to
                ScrollToText.helpWithModifiers(ParameterName.CONTAINS, ParameterName.REGEX, ParameterName.ROLE),
            ParameterName.TO_TAG to ScrollToText.TAG_OPTION_HELP,
            ParameterName.TO_INDEX to ScrollToText.INDEX_OPTION_HELP,
            ParameterName.TO_MARK to McpMarkText.markParameterHelp("scroll to"),
            ParameterName.MAX_STEPS to
                ScrollText.maxStepsHelp(
                    SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS,
                    SCROLL_UNTIL_DEFAULT_MAX_STEPS,
                    "${ParameterName.UNTIL} or ${ParameterName.TO}",
                ),
            ParameterName.TIMEOUT_MS to
                ScrollText.timeoutHelp(SCROLL_UNTIL_DEFAULT_TIMEOUT_MS, McpToolText.MILLISECONDS, ParameterName.UNTIL),
        )

private fun scrollWaitParameters(): Map<String, String> =
    optionalTargetWaitParameters(
        ParameterName.IN,
        ParameterName.IN_TAG,
        ParameterName.IN_MARK,
        ParameterName.TO,
        ParameterName.TO_TAG,
        ParameterName.TO_MARK,
    )

internal fun dragParameters(): Map<String, String> =
    targetParameters(DRAG_NAME) +
        mapOf(
            ParameterName.TO to DragText.toHelp(ParameterName.TO_CONTAINS),
            ParameterName.TO_CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
            ParameterName.TO_TAG to DragText.TO_TAG_OPTION_HELP,
            ParameterName.TO_INDEX to DragText.TO_INDEX_OPTION_HELP,
            ParameterName.TO_ROLE to SelectorText.ROLE_OPTION_HELP,
            ParameterName.TO_REGEX to SelectorText.REGEX_OPTION_HELP,
            ParameterName.TO_AT to McpToolText.pointHelp(GestureText.atMeaning(DRAG_TO_VERB)),
            ParameterName.TO_MARK to McpMarkText.markParameterHelp(DRAG_TO_VERB),
            ParameterName.VIA to McpToolText.pointListHelp(DragText.VIA_MEANING, DRAG_MAX_VIA_POINTS),
            ParameterName.STEPS to DragText.stepsHelp(DRAG_MIN_STEPS, DRAG_MAX_STEPS, DRAG_DEFAULT_STEPS),
            ParameterName.DURATION_MS to
                DragText.durationHelp(DRAG_DEFAULT_DURATION_MS, DRAG_MAX_DURATION_MS, McpToolText.MILLISECONDS),
        )
