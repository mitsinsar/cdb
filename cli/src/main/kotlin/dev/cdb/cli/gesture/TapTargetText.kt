package dev.cdb.cli.gesture

internal object TapTargetText {
    fun needsOneTarget(names: TapTargetNames): String {
        val choices = listOfNotNull(names.selector.text, names.selector.tag, names.at, names.mark)
        return "Give exactly one of ${choices.dropLast(1).joinToString(", ")} or ${choices.last()}."
    }

    fun indexNeedsAnElement(names: TapTargetNames): String =
        "${names.selector.index} picks among matching elements, so it does not go with ${names.at}."
}
