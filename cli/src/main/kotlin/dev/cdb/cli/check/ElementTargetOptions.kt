package dev.cdb.cli.check

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import dev.cdb.cli.gesture.MARK_FLAG
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.containsOption
import dev.cdb.cli.selector.indexOption
import dev.cdb.cli.selector.markOption
import dev.cdb.cli.selector.regexOption
import dev.cdb.cli.selector.roleOption
import dev.cdb.cli.selector.tagOption
import dev.cdb.protocol.request.TapTarget

internal class ElementTargetOptions(
    tagHelp: String,
    indexHelp: String,
    markHelp: String,
) : OptionGroup() {
    private val isSubstringMatch by containsOption(TAP_FLAGS.selector.contains)
    private val isRegex by regexOption(TAP_FLAGS.selector.regex)
    private val tag by tagOption(TAP_FLAGS.selector.tag, tagHelp)
    private val role by roleOption(TAP_FLAGS.selector.role)
    private val index by indexOption(TAP_FLAGS.selector.index, indexHelp)
    private val mark by markOption(MARK_FLAG, markHelp)

    val isIndexGiven: Boolean get() = index != null

    fun isGiven(text: String?): Boolean = !selector(text).isEmpty() || mark != null

    fun draftChoice(text: String?): TapDraftChoice = chooseElementDraft(selector(text), mark, ELEMENT_FLAGS)

    fun input(
        text: String?,
        point: TapTarget.At?,
    ): TapTargetInput = TapTargetInput(selector(text), point, mark)

    private fun selector(text: String?): ElementSelector =
        ElementSelector(text, isSubstringMatch, isRegex, tag, role, index)
}
