package dev.cdb.cli.state

import dev.cdb.cli.closestSuffix
import dev.cdb.cli.text.quoted

internal object StateText {
    const val HELP = "Read the state an app registers with cdb-hooks, as JSON."
    const val EXAMPLE = "Example: cdb state currentPage"
    const val NAME_HELP = "The state to read. Without it, every state the app registers."

    fun noState(appLabel: String): String =
        "$appLabel registers no state. An app exposes state with cdb-hooks: see docs/hooks.md."

    fun noStateNamed(
        name: String,
        appLabel: String,
        closest: List<String>,
    ): String {
        if (closest.isEmpty()) return "No state ${quoted(name)} in $appLabel: it registers no state with cdb-hooks."
        return "No state ${quoted(name)} in $appLabel.${closestSuffix(closest)}"
    }
}
