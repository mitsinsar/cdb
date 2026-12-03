package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.output.Localization

// Only the long form, so a text such as -hh is refused as an option instead of printing help.
private const val HELP_OPTION = "--help"

internal fun CliktCommand.keepTextOutOfErrors(
    extraArgument: String,
    unknownOption: String,
) {
    context {
        localization = TextArgumentLocalization(extraArgument, unknownOption)
        helpOptionNames = setOf(HELP_OPTION)
    }
}

// Clikt repeats an unexpected argument or an unknown option in its error, and for a text that is typed, pasted or put
// on the clipboard that word may be part of the text, such as a password. These messages name neither; they name only
// cdb's own options.
private class TextArgumentLocalization(
    private val extraArgument: String,
    private val unknownOption: String,
) : Localization {
    override fun extraArgumentOne(name: String): String = extraArgument

    override fun extraArgumentMany(
        name: String,
        count: Int,
    ): String = extraArgument

    override fun noSuchOption(
        name: String,
        possibilities: List<String>,
    ): String =
        when (possibilities.size) {
            0 -> unknownOption
            1 -> "$unknownOption Did you mean ${possibilities.single()}?"
            else -> "$unknownOption Did you mean one of ${possibilities.joinToString(", ")}?"
        }
}
