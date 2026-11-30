package dev.cdb.cli.check

import dev.cdb.cli.text.joinedWithAnd

internal object CheckRefusalText {
    fun oneCheck(names: CheckNames): String = "Give at most one of ${joinedWithAnd(names.all())}."

    fun invalidPattern(
        names: CheckNames,
        problem: String,
    ): String = "${names.valueRegex} needs a valid pattern, but the $problem."
}
