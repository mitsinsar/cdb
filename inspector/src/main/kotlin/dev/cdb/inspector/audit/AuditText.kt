package dev.cdb.inspector.audit

object AuditText {
    const val UNLABELLED_CONTROL = "Control with no label: a screen reader announces only its role."
    const val UNNAMED_ELEMENT = "Element with no name: fine if it is only decorative."

    fun sentenceFor(problem: LabelProblem): String =
        when (problem) {
            LabelProblem.UNLABELLED_CONTROL -> UNLABELLED_CONTROL
            LabelProblem.UNNAMED_ELEMENT -> UNNAMED_ELEMENT
        }
}
