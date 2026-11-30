package dev.cdb.cli.selector

internal object SelectorText {
    const val CONTAINS_OPTION_HELP = "Match the text anywhere in the element's name."
    const val INDEX_OPTION_HELP = "Which match to tap when several match, counting from 0."
    const val ROLE_OPTION_HELP =
        "Role of the element as dump prints it, for example \"push button\". With a text or tag it narrows that match."
    const val REGEX_OPTION_HELP =
        "Read the text as a regular expression that may match anywhere in the element's name. Anchor it with ^ and \$."

    fun containsNeedsText(names: SelectorNames): String = "${names.contains} matches a text, so it needs one."

    fun regexNeedsText(names: SelectorNames): String = "${names.regex} reads a text as a pattern, so it needs one."

    fun containsWithRegex(names: SelectorNames): String = "Give at most one of ${names.contains} and ${names.regex}."

    fun invalidPattern(
        names: SelectorNames,
        problem: String,
    ): String = "${names.regex} needs a valid pattern, but the $problem."
}
