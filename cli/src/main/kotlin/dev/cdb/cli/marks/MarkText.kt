package dev.cdb.cli.marks

internal object MarkText {
    const val PARTIAL_TREE =
        "The tree was too large or the app too busy to read it all in time, so some elements have no number."

    fun nothingToNumber(
        window: Int,
        appName: String,
    ): String = "No element in window $window of $appName can be numbered; the picture has no boxes."

    fun capped(
        limit: Int,
        unnumberedCount: Int,
    ): String =
        "Numbered the first $limit elements; $unnumberedCount more have no number. Pick a smaller window with -w."

    fun unsaved(
        appLabel: String,
        reason: String,
    ): String = "Could not save the numbers of $appLabel ($reason), so --mark will not find them."

    fun noFont(reason: String): String =
        "Could not draw the numbers, because Java found no font on this machine ($reason). " +
            "Install fontconfig and a font, for example fonts-dejavu."
}
