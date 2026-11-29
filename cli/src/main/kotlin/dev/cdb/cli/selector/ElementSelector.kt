package dev.cdb.cli.selector

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch

internal data class ElementSelector(
    val text: String?,
    val isSubstringMatch: Boolean,
    val tag: String?,
    val index: Int?,
) {
    fun textTarget(): TapTarget? = text?.let { value -> TapTarget.ByText(value, textMatch(), index) }

    fun tagTarget(): TapTarget? = tag?.let { value -> TapTarget.ByTag(value, index) }

    fun isEmpty(): Boolean = text == null && tag == null && !isSubstringMatch && index == null

    private fun textMatch(): TextMatch = if (isSubstringMatch) TextMatch.CONTAINS else TextMatch.EXACT
}
