package dev.cdb.cli.gesture

internal object TapTargetText {
    fun needsOneTarget(names: TapTargetNames): String =
        "Give exactly one of ${names.selector.text}, ${names.selector.tag} or ${names.at}."

    fun indexNeedsAnElement(names: TapTargetNames): String =
        "${names.selector.index} picks among matching elements, so it does not go with ${names.at}."
}
