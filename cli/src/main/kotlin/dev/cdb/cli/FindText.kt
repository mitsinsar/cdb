package dev.cdb.cli

internal object FindText {
    const val HELP = "List the elements that match a text, a test tag or a role."
    const val EXAMPLE = "Example: cdb find --role \"check box\"\n\nExample: cdb find \"Volume\" --value"
    const val VALUE_OPTION_HELP = "Print only each match's value, one per line, empty when it has none."
    const val TEXT_HELP = "Text of the elements to find: an exact match on their name, unless --contains is given."
    const val INDEX_OPTION_HELP = "Print only this match when several match, counting from 0."
    const val VALUE_WITH_JSON = "--value prints text, so it cannot be combined with --json."
    const val TAG_HELP = "Test tag of the elements to find."
    const val NEEDS_ONE_SELECTOR = "Give exactly one of a text, --tag or --role."
}
