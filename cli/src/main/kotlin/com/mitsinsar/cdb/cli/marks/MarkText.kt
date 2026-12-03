package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.text.markText
import com.mitsinsar.cdb.protocol.request.FIRST_MARK_NUMBER
import com.mitsinsar.cdb.protocol.request.TapTarget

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

    fun unsavedAndStale(
        appLabel: String,
        saveReason: String,
        forgetReason: String,
    ): String =
        "Could not save the numbers of $appLabel ($saveReason) or remove the earlier ones ($forgetReason), " +
            "so --mark may still use the numbers of an earlier screenshot."

    fun otherWindow(
        mark: TapTarget.ByMark,
        windowIndex: Int,
        windowName: String,
    ): String =
        "${markText(mark).replaceFirstChar(Char::uppercaseChar)} is in window ${mark.element.windowIndex} " +
            "of the numbered screenshot, but $windowName names window $windowIndex. " +
            "Leave out $windowName: the number already names its window."

    fun noFont(reason: String): String =
        "Could not draw the numbers, because Java found no font on this machine ($reason). " +
            "Install fontconfig and a font, for example fonts-dejavu."

    fun noNumbers(
        appLabel: String,
        retake: String,
    ): String = "There are no numbered elements for $appLabel yet. Take a numbered screenshot first: $retake"

    fun notInSet(
        number: Int,
        appLabel: String,
        lastNumber: Int?,
    ): String = "There is no element $number in the last numbered screenshot of $appLabel; ${numbersText(lastNumber)}."

    fun unreadable(
        appLabel: String,
        location: String,
        reason: String,
    ): String =
        "Could not read the numbered elements of $appLabel from $location: $reason. Take a new numbered screenshot."

    private fun numbersText(lastNumber: Int?): String {
        if (lastNumber == null) return "it numbered no elements"
        return "it has $FIRST_MARK_NUMBER to $lastNumber"
    }
}
