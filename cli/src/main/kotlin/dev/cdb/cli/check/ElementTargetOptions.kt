package dev.cdb.cli.check

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.containsOption
import dev.cdb.cli.selector.indexOption
import dev.cdb.cli.selector.regexOption
import dev.cdb.cli.selector.roleOption
import dev.cdb.cli.selector.tagOption

internal class ElementTargetOptions(
    tagHelp: String,
    indexHelp: String,
) : OptionGroup() {
    private val isSubstringMatch by containsOption(TAP_FLAGS.selector.contains)
    private val isRegex by regexOption(TAP_FLAGS.selector.regex)
    private val tag by tagOption(TAP_FLAGS.selector.tag, tagHelp)
    private val role by roleOption(TAP_FLAGS.selector.role)
    private val index by indexOption(TAP_FLAGS.selector.index, indexHelp)

    val isIndexGiven: Boolean get() = index != null

    fun selector(text: String?): ElementSelector = ElementSelector(text, isSubstringMatch, isRegex, tag, role, index)

    fun choice(text: String?): TapTargetChoice = chooseElementTarget(selector(text), TAP_FLAGS.selector)
}
