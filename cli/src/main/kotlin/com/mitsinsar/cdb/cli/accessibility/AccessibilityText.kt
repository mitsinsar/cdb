package com.mitsinsar.cdb.cli.accessibility

import com.mitsinsar.cdb.inspector.audit.LabelProblem

internal object AccessibilityText {
    const val HELP = "List the controls and elements a screen reader cannot name."
    const val EXAMPLE = "Example: cdb accessibility -w 0"
    const val WINDOW_OPTION_HELP =
        "Window to audit, by title or by index. A number is an index. All windows by default."
    const val PARTIAL_TREE =
        "Warning: the tree was too large or the app too busy to read it all in time, " +
            "so this report may miss elements. Select one window with -w, or retry."
    private const val UNLABELLED_CONTROL_WORDS = "unlabelled control"
    private const val UNNAMED_ELEMENT_WORDS = "unnamed element"

    fun problemWords(problem: LabelProblem): String =
        when (problem) {
            LabelProblem.UNLABELLED_CONTROL -> UNLABELLED_CONTROL_WORDS
            LabelProblem.UNNAMED_ELEMENT -> UNNAMED_ELEMENT_WORDS
        }

    fun everythingNamed(appLabel: String): String =
        "Every control and element in $appLabel has a name a screen reader can read."
}
