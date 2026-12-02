package dev.cdb.cli

import dev.cdb.cli.check.PointSearch
import dev.cdb.cli.dump.windowHeader
import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.quoted
import dev.cdb.cli.text.sizeText
import dev.cdb.protocol.tree.WindowTree

internal object FindText {
    const val VERB = "find"
    const val HELP = "List the elements that match a text, a test tag or a role, or that are under a point."
    const val EXAMPLE =
        "Example: cdb find --role \"check box\"\n\nExample: cdb find \"Volume\" --value\n\nExample: cdb find --at 56,24"
    const val VALUE_OPTION_HELP = "Print only each match's value, one per line, empty when it has none."
    const val INDEX_OPTION_HELP = "Print only this match when several match, counting from 0."
    const val VALUE_WITH_JSON = "--value prints text, so it cannot be combined with --json."
    const val TAG_HELP = "Test tag of the elements to find."
    val MARK_HELP = GestureText.markHelp(VERB)
    const val AT_MEANING =
        "Window point to list the showing elements under, topmost first, in the coordinates dump prints"
    const val AT_OPTION_HELP = "$AT_MEANING, as x,y."

    fun textHelp(containsName: String): String =
        "Text of the elements to find: an exact match on their name, unless $containsName is given."

    fun nothingAt(
        search: PointSearch,
        window: WindowTree,
    ): String =
        "Nothing at ${pointText(search.point)} in ${windowHeader(window)} of ${search.appLabel}; " +
            "the window is ${sizeText(window.root.bounds)}."

    fun severalWindowsAt(
        search: PointSearch,
        windows: List<WindowTree>,
        windowFlag: String,
    ): String {
        val choices = windows.joinToString(", ") { window -> "${window.index} ${quoted(window.title)}" }
        return "Several windows are showing in ${search.appLabel}: $choices. " +
            "Pick one with $windowFlag to find at ${pointText(search.point)}."
    }
}
