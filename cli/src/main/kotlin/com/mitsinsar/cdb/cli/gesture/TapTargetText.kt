package com.mitsinsar.cdb.cli.gesture

internal object TapTargetText {
    fun needsOneTarget(names: TapTargetNames): String =
        exactlyOneOf(listOf(names.selector.text, names.selector.tag, names.at, names.mark))

    fun needsOneTargetOrRole(names: TapTargetNames): String =
        exactlyOneOf(listOf(names.selector.text, names.selector.tag, names.selector.role, names.at, names.mark))

    fun indexNeedsAnElement(names: TapTargetNames): String =
        "${names.selector.index} picks among matching elements, so it does not go with ${names.at}."

    private fun exactlyOneOf(choices: List<String>): String =
        "Give exactly one of ${choices.dropLast(1).joinToString(", ")} or ${choices.last()}."
}
