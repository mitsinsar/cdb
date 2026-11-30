package dev.cdb.cli.check

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import dev.cdb.cli.FindText
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.containsOption
import dev.cdb.cli.selector.indexOption
import dev.cdb.cli.selector.regexOption
import dev.cdb.cli.selector.roleOption
import dev.cdb.cli.selector.tagOption

internal class FindTargetOptions : OptionGroup() {
    private val isSubstringMatch by containsOption(TAP_FLAGS.selector.contains)
    private val isRegex by regexOption(TAP_FLAGS.selector.regex)
    private val tag by tagOption(TAP_FLAGS.selector.tag, FindText.TAG_HELP)
    private val role by roleOption(TAP_FLAGS.selector.role)
    private val index by indexOption(TAP_FLAGS.selector.index, FindText.INDEX_OPTION_HELP)

    fun choice(text: String?): TapTargetChoice =
        chooseFindTarget(ElementSelector(text, isSubstringMatch, isRegex, tag, role, index))
}
