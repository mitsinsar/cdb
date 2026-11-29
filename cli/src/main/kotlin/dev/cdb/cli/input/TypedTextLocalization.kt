package dev.cdb.cli.input

import com.github.ajalt.clikt.output.Localization
import dev.cdb.cli.InputText

// Clikt repeats an unexpected argument or an unknown option in its error, and for cdb type that word may be part of
// the text to type, such as a password. These messages name neither; they name only cdb's own options.
internal object TypedTextLocalization : Localization {
    override fun extraArgumentOne(name: String): String = InputText.EXTRA_ARGUMENT

    override fun extraArgumentMany(
        name: String,
        count: Int,
    ): String = InputText.EXTRA_ARGUMENT

    override fun noSuchOption(
        name: String,
        possibilities: List<String>,
    ): String = InputText.unknownOption(possibilities)
}
