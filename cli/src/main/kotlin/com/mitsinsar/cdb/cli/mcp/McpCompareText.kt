package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.screenshot.compare.CHANNEL_MAX
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName

internal object McpCompareText {
    const val NEEDS_OUTPUT =
        "${ParameterName.COMPARE} needs ${ParameterName.OUTPUT}: " +
            "the file to save this screenshot to, as cdb screenshot -o does."
    val SAVE_BASELINE = "a screenshot whose ${quoted(ParameterName.OUTPUT)} is"
    const val COMPARE_HELP =
        "Baseline PNG to compare with. The answer succeeds when the comparison ran; compare.matches says " +
            "whether they match, and a second image shows the difference."
    const val TOLERANCE_HELP =
        "Share of compared pixels that may differ, as a number of percent from 0 to 100 (0.5 for 0.5%). 0 by default."
    const val MASKS_HELP =
        "Rectangles to leave out of the comparison, each as \"x,y,width,height\" in window coordinates."
    const val MASK_TAGS_HELP = "Test tags whose elements are left out of the comparison."
    val TOLERANCE_OUT_OF_RANGE =
        "${quoted(ParameterName.TOLERANCE)} needs a number of percent from 0 to 100, such as 0.5 for 0.5%."

    fun thresholdOutOfRange(threshold: Int): String =
        "${quoted(ParameterName.THRESHOLD)} needs a number from 0 to $CHANNEL_MAX, not $threshold."
}
