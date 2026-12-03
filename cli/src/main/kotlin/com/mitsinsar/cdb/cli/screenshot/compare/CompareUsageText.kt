package com.mitsinsar.cdb.cli.screenshot.compare

internal object CompareUsageText {
    fun marksWithCompare(marks: String): String =
        "$marks draws boxes on the screenshot, so it cannot be compared with a baseline. Leave out one of them."

    fun needsCompare(
        flag: String,
        compare: String,
    ): String = "$flag needs $compare."
}
