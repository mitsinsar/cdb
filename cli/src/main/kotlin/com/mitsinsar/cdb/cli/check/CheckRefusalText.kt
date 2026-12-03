package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.text.joinedWithAnd

internal object CheckRefusalText {
    fun oneCheck(names: CheckNames): String = "Give at most one of ${joinedWithAnd(names.all())}."

    fun goneTakesNoIndex(names: AssertCheckNames): String = SelectorText.goneTakesNoIndex(names.check.gone, names.index)

    fun invalidPattern(
        names: CheckNames,
        problem: String,
    ): String = "${names.valueRegex} needs a valid pattern, but the $problem."
}
