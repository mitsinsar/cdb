package dev.cdb.cli.accessibility

import dev.cdb.inspector.audit.LabelProblem

internal object AccessibilityText {
    const val HELP = "List the controls and elements a screen reader cannot name."
    const val EXAMPLE = "Example: cdb accessibility -w 0"
    const val WINDOW_OPTION_HELP =
        "Window to audit, by title or by index. A number is an index. All windows by default."
    const val PARTIAL_TREE =
        "Warning: the tree was too large or the app too busy to read it all in time, " +
            "so this report may miss elements. Select one window with -w, or retry."
    const val EVERY_CONTROL_LABELLED = "Every control has a label."
    private const val UNLABELLED_CONTROL_WORDS = "unlabelled control"
    private const val UNNAMED_ELEMENT_WORDS = "unnamed element"

    fun problemWords(problem: LabelProblem): String =
        when (problem) {
            LabelProblem.UNLABELLED_CONTROL -> UNLABELLED_CONTROL_WORDS
            LabelProblem.UNNAMED_ELEMENT -> UNNAMED_ELEMENT_WORDS
        }

    fun everythingNamed(appLabel: String): String =
        "Every control and element in $appLabel has a name a screen reader can read."

    fun unlabelledControls(count: Int): String =
        if (count == 1) "1 control has no label." else "$count controls have no label."

    fun unnamedElements(count: Int): String =
        if (count == 1) {
            "1 element has no name, which is fine if it is only decorative."
        } else {
            "$count elements have no name, which is fine if they are only decorative."
        }
}
