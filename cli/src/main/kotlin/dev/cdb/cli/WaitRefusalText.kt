package dev.cdb.cli

import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.text.joinedWithAnd
import dev.cdb.cli.wait.ConditionNames

internal object WaitRefusalText {
    fun needsOneTarget(names: ConditionNames): String =
        "Give exactly one of ${names.selector.text}, ${names.selector.tag} or ${names.mark}, or ${names.idle}."

    fun oneCondition(names: ConditionNames): String =
        "Give at most one of " +
            joinedWithAnd(listOf(names.gone, names.changes, names.idle) + names.check.valueAndState()) + "."

    fun goneTakesNoIndex(names: ConditionNames): String =
        SelectorText.goneTakesNoIndex(names.gone, names.selector.index)

    fun idleTakesNoSelector(names: ConditionNames): String =
        "${names.idle} waits for the whole app, so it takes none of ${names.selector.text}, " +
            "${names.selector.tag}, ${names.selector.role}, ${names.selector.contains}, " +
            "${names.selector.regex}, ${names.selector.index} or ${names.mark}."
}
