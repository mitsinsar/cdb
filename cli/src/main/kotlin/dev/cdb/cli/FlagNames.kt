package dev.cdb.cli

import dev.cdb.cli.gesture.DRAG_END_FLAGS
import dev.cdb.cli.gesture.SCROLL_FLAGS
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import dev.cdb.protocol.request.FEATURE_SELECTOR_ROLE

internal const val CHECKS_CLI_NAME = "the value and state checks"

internal data class FlagNames(
    val element: String,
    val container: String,
    val dragTo: String,
    val role: String,
    val regex: String,
    val checks: String,
)

internal val CLI_FLAG_NAMES =
    FlagNames(
        element = TAP_FLAGS.selector.index,
        container = SCROLL_FLAGS.container.index,
        dragTo = DRAG_END_FLAGS.selector.index,
        role = TAP_FLAGS.selector.role,
        regex = TAP_FLAGS.selector.regex,
        checks = CHECKS_CLI_NAME,
    )

internal fun indexNameFor(
    command: Command,
    names: FlagNames,
): String =
    when (command) {
        is Command.Scroll, is Command.ScrollUntil -> names.container
        is Command.Drag -> MissText.eitherName(names.element, names.dragTo)
        else -> names.element
    }

internal fun flagNameFor(
    feature: String,
    names: FlagNames,
): String =
    when (feature) {
        FEATURE_SELECTOR_ROLE -> names.role
        FEATURE_SELECTOR_REGEX -> names.regex
        FEATURE_ELEMENT_CHECKS -> names.checks
        else -> feature
    }
