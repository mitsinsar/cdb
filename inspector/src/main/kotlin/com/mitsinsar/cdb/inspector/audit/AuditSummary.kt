package com.mitsinsar.cdb.inspector.audit

fun auditSummary(
    unlabelledControls: Int,
    unnamedElements: Int,
): String {
    val elementSentence = AuditText.unnamedElements(unnamedElements).takeIf { unnamedElements > 0 }
    return listOfNotNull(controlSentenceOf(unlabelledControls), elementSentence).joinToString(" ")
}

private fun controlSentenceOf(unlabelledControls: Int): String {
    if (unlabelledControls == 0) return AuditText.EVERY_CONTROL_LABELLED
    return AuditText.unlabelledControls(unlabelledControls)
}
