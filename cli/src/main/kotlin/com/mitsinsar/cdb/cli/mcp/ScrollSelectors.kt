package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.mcp.tools.cdb.ScrollRequest

internal data class ScrollSelectors(
    val until: ElementSelector,
    val to: ElementSelector,
)

internal fun scrollSelectors(request: ScrollRequest): ScrollSelectors {
    val isToRequested = request.to != null || request.toTag != null || request.toMark != null
    if (isToRequested) return ScrollSelectors(untilWithoutModifiers(request), toWithModifiers(request))
    return ScrollSelectors(untilWithModifiers(request), toWithoutModifiers(request))
}

private fun untilWithoutModifiers(request: ScrollRequest): ElementSelector =
    ElementSelector(
        request.until,
        isSubstringMatch = false,
        isRegex = false,
        request.untilTag,
        role = null,
        index = null,
    )

private fun untilWithModifiers(request: ScrollRequest): ElementSelector =
    ElementSelector(request.until, request.contains, request.regex, request.untilTag, request.role, index = null)

private fun toWithModifiers(request: ScrollRequest): ElementSelector =
    ElementSelector(request.to, request.contains, request.regex, request.toTag, request.role, request.toIndex)

private fun toWithoutModifiers(request: ScrollRequest): ElementSelector =
    ElementSelector(request.to, isSubstringMatch = false, isRegex = false, request.toTag, role = null, request.toIndex)
