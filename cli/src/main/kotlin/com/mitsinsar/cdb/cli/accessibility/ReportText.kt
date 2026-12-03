package com.mitsinsar.cdb.cli.accessibility

import com.mitsinsar.cdb.cli.MissText

internal sealed interface ReportText {
    data class Printed(
        val text: String,
    ) : ReportText

    data class NoWindow(
        val note: String,
    ) : ReportText
}

internal fun reportTextOf(
    report: AccessibilityReport,
    appLabel: String,
): ReportText {
    if (report.windows.isEmpty()) return ReportText.NoWindow(MissText.noWindowShowing(appLabel))
    return ReportText.Printed(AccessibilityPrinter.text(report, appLabel))
}
