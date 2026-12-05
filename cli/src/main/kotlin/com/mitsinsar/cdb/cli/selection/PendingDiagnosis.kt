package com.mitsinsar.cdb.cli.selection

private const val NOT_YET_DIAGNOSED = "not yet diagnosed"

internal class PendingDiagnosis(
    diagnose: () -> List<DiagnosisLine>,
) {
    private val diagnosed = lazy(diagnose)

    val lines: List<DiagnosisLine> by diagnosed

    override fun equals(other: Any?): Boolean = other is PendingDiagnosis && lines == other.lines

    override fun hashCode(): Int = lines.hashCode()

    // Printing a failure, for example in a log or an assertion message, must not start the diagnosis.
    override fun toString(): String = if (diagnosed.isInitialized()) lines.toString() else NOT_YET_DIAGNOSED

    companion object {
        val NONE: PendingDiagnosis = PendingDiagnosis { emptyList() }
    }
}
