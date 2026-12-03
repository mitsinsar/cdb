package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.selector.containsOption
import com.mitsinsar.cdb.cli.selector.indexOption
import com.mitsinsar.cdb.cli.selector.markOption
import com.mitsinsar.cdb.cli.selector.regexOption
import com.mitsinsar.cdb.cli.selector.roleOption
import com.mitsinsar.cdb.cli.selector.tagOption

internal class TapTargetOptions(
    verb: String,
) : OptionGroup() {
    private val isSubstringMatch by containsOption(TAP_FLAGS.selector.contains)
    private val isRegex by regexOption(TAP_FLAGS.selector.regex)
    private val tag by tagOption(TAP_FLAGS.selector.tag, GestureText.tagHelp(verb))
    private val role by roleOption(TAP_FLAGS.selector.role)
    private val point by tapPointOption(TAP_FLAGS.at, GestureText.atHelp(verb))
    private val index by indexOption(TAP_FLAGS.selector.index, SelectorText.INDEX_OPTION_HELP)
    private val mark by markOption(MARK_FLAG, GestureText.markHelp(verb))

    fun choice(text: String?): TapDraftChoice {
        val selector = ElementSelector(text, isSubstringMatch, isRegex, tag, role, index)
        return chooseTapDraft(TapTargetInput(selector, point, mark), TAP_FLAGS)
    }
}

internal fun CliktCommand.tapDraftOrUsageError(choice: TapDraftChoice): TargetDraft =
    when (choice) {
        is TapDraftChoice.Chosen -> choice.target
        is TapDraftChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }
