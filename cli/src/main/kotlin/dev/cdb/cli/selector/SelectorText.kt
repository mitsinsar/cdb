package dev.cdb.cli.selector

internal object SelectorText {
    const val CONTAINS_OPTION_HELP = "Match the text anywhere in the element's name."
    const val INDEX_OPTION_HELP = "Which match to tap when several match, counting from 0."

    fun containsNeedsText(names: SelectorNames): String = "${names.contains} matches a text, so it needs one."
}
