package dev.cdb.cli.check

import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.text.joinedWithAnd

internal object CheckRefusalText {
    fun oneCheck(names: CheckNames): String = "Give at most one of ${joinedWithAnd(names.all())}."

    fun goneTakesNoIndex(names: CheckNames): String =
        SelectorText.goneTakesNoIndex(names.gone, TAP_FLAGS.selector.index)

    fun invalidPattern(
        names: CheckNames,
        problem: String,
    ): String = "${names.valueRegex} needs a valid pattern, but the $problem."
}
