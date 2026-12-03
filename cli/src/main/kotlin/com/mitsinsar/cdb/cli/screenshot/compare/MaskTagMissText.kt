package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.ScreenshotFlagNames

internal object MaskTagMissText {
    fun unknownTag(miss: MaskTagMiss): String =
        "No element in window ${miss.windowIndex} of ${miss.appName} has the test tag \"${miss.tag}\", " +
            "so it cannot be masked. Run cdb dump --compact to see the tags."

    fun tagNotRead(miss: MaskTagMiss): String =
        "No element with the test tag \"${miss.tag}\" was found in window ${miss.windowIndex} of ${miss.appName}, " +
            "but the tree was too large or the app too busy to read it all in time, so it may be there. " +
            "Try again, or mask its area with ${ScreenshotFlagNames.MASK} x,y,width,height."
}
