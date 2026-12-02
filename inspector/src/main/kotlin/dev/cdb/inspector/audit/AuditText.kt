package dev.cdb.inspector.audit

object AuditText {
    const val UNLABELLED_CONTROL = "Control with no label: a screen reader announces only its role."
    const val UNNAMED_ELEMENT = "Element with no name: fine if it is only decorative."
    const val EVERY_CONTROL_LABELLED = "Every control has a label."

    fun sentenceFor(problem: LabelProblem): String =
        when (problem) {
            LabelProblem.UNLABELLED_CONTROL -> UNLABELLED_CONTROL
            LabelProblem.UNNAMED_ELEMENT -> UNNAMED_ELEMENT
        }

    fun unlabelledControls(count: Int): String =
        if (count == 1) "1 control has no label." else "$count controls have no label."

    fun unnamedElements(count: Int): String =
        if (count == 1) {
            "1 element has no name, which is fine if it is only decorative."
        } else {
            "$count elements have no name, which is fine if they are only decorative."
        }
}
