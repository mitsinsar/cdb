package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import dev.cdb.cli.GestureText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.selector.containsOption
import dev.cdb.cli.selector.indexOption
import dev.cdb.cli.selector.markOption
import dev.cdb.cli.selector.regexOption
import dev.cdb.cli.selector.roleOption
import dev.cdb.cli.selector.tagOption
import dev.cdb.protocol.request.TapTarget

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

internal fun CliktCommand.tapTargetOrUsageError(choice: TapTargetChoice): TapTarget =
    when (choice) {
        is TapTargetChoice.Chosen -> choice.target
        is TapTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }
