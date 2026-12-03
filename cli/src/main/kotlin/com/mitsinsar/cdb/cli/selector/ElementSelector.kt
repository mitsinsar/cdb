package com.mitsinsar.cdb.cli.selector

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch

internal data class ElementSelector(
    val text: String?,
    val isSubstringMatch: Boolean,
    val isRegex: Boolean,
    val tag: String?,
    val role: String?,
    val index: Int?,
) {
    fun textTarget(): TapTarget? = text?.let { value -> TapTarget.ByText(value, textMatch(), index, role) }

    fun tagTarget(): TapTarget? = tag?.let { value -> TapTarget.ByTag(value, index, role) }

    fun roleTarget(): TapTarget? {
        if (text != null || tag != null) return null
        return role?.let { value -> TapTarget.ByRole(value, index) }
    }

    fun isEmpty(): Boolean =
        text == null && tag == null && role == null && !isSubstringMatch && !isRegex && index == null

    private fun textMatch(): TextMatch =
        when {
            isRegex -> TextMatch.REGEX
            isSubstringMatch -> TextMatch.CONTAINS
            else -> TextMatch.EXACT
        }
}
