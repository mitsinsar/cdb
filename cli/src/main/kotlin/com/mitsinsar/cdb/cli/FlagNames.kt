package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.cli.dialog.FileDialogNames
import com.mitsinsar.cdb.cli.gesture.DRAG_END_FLAGS
import com.mitsinsar.cdb.cli.gesture.MARK_FLAG
import com.mitsinsar.cdb.cli.gesture.SCROLL_FLAGS
import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS
import com.mitsinsar.cdb.cli.gesture.VIA_FLAG
import com.mitsinsar.cdb.cli.window.WINDOW_FLAG
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE

internal const val CHECKS_CLI_NAME = "the value and state checks"
private const val SCREENSHOT_TREE_CLI_NAME = "--marks or --mask-tag"
private const val RETAKE_MARKS_CLI_HINT = "cdb screenshot --marks"
private val SCROLL_UNTIL_CLI_NAME = "cdb scroll ${SCROLL_FLAGS.until.text}"
private val SCROLL_TO_CLI_NAME = "cdb scroll ${SCROLL_FLAGS.to.text}"
private const val CLEAR_FIELD_CLI_NAME = "--clear with an empty text"

internal data class FlagNames(
    val element: String,
    val container: String,
    val dragTo: String,
    val role: String,
    val regex: String,
    val checks: String,
    val mark: String,
    val screenshotTree: String,
    val retakeMarks: String,
    val window: String,
    val clearField: String,
    val via: String,
    val scrollUntil: String,
    val scrollTo: String,
    val fileDialog: FileDialogNames,
)

internal val CLI_FLAG_NAMES =
    FlagNames(
        element = TAP_FLAGS.selector.index,
        container = SCROLL_FLAGS.container.index,
        dragTo = DRAG_END_FLAGS.selector.index,
        role = TAP_FLAGS.selector.role,
        regex = TAP_FLAGS.selector.regex,
        checks = CHECKS_CLI_NAME,
        mark = MARK_FLAG,
        screenshotTree = SCREENSHOT_TREE_CLI_NAME,
        retakeMarks = RETAKE_MARKS_CLI_HINT,
        window = WINDOW_FLAG,
        clearField = CLEAR_FIELD_CLI_NAME,
        via = VIA_FLAG,
        scrollUntil = SCROLL_UNTIL_CLI_NAME,
        scrollTo = SCROLL_TO_CLI_NAME,
        fileDialog = CLI_FILE_DIALOG_NAMES,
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
        FEATURE_SELECTOR_MARK -> names.mark
        FEATURE_SCREENSHOT_TREE -> names.screenshotTree
        FEATURE_CLEAR_FIELD -> names.clearField
        FEATURE_DRAG_VIA -> names.via
        else -> feature
    }
