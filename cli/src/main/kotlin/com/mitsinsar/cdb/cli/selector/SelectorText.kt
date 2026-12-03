package com.mitsinsar.cdb.cli.selector

internal object SelectorText {
    const val CONTAINS_OPTION_HELP = "Match the text anywhere in the element's name."
    const val INDEX_OPTION_HELP = "Which match to tap when several match, counting from 0."
    const val ROLE_OPTION_HELP =
        "Role of the element as dump prints it, for example \"push button\". With a text or tag it narrows that match."
    const val MARK_SOURCE = "from the last numbered screenshot (cdb screenshot --marks)"
    const val REGEX_OPTION_HELP =
        "Read the text as a regular expression that may match anywhere in the element's name. Anchor it with ^ and \$."

    fun needsOneSelector(names: SelectorNames): String =
        "Give exactly one of ${names.text}, ${names.tag} or ${names.role}."

    fun indexWithMark(
        indexName: String,
        markName: String,
    ): String =
        "$indexName picks one of several matches, and $markName already names one element; leave out $indexName."

    fun goneTakesNoIndex(
        goneName: String,
        indexName: String,
    ): String = "$goneName passes only when no element matches at all, so it takes no $indexName."

    fun containsNeedsText(names: SelectorNames): String {
        if (isTextArgument(names)) return "${names.contains} matches a text, so it needs one."
        return "${names.contains} matches the text of ${names.text}, so it needs ${names.text}."
    }

    fun regexNeedsText(names: SelectorNames): String {
        if (isTextArgument(names)) return "${names.regex} reads a text as a pattern, so it needs one."
        return "${names.regex} reads the text of ${names.text} as a pattern, so it needs ${names.text}."
    }

    fun containsWithRegex(names: SelectorNames): String = "Give at most one of ${names.contains} and ${names.regex}."

    fun invalidPattern(
        names: SelectorNames,
        problem: String,
    ): String = "${names.regex} needs a valid pattern, but the $problem."

    private fun isTextArgument(names: SelectorNames): Boolean = names.text == TEXT_ARGUMENT
}
