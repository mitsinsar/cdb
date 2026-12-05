package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.PatternSearch
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.UiNode

private const val SEGMENT_SEPARATOR = ", "

internal fun textMatchesAmong(
    nodes: List<UiNode>,
    text: String,
    match: TextMatch,
): List<UiNode> {
    val hasText = textMatcherOf(text, match)
    val matches = nodes.filter { node -> hasText(node.name) }
    if (matches.isNotEmpty() || match != TextMatch.EXACT) return matches
    val sharingFirstSegment = nodes.filter { node -> hasFirstSegment(node.name, text) }
    return if (sharingFirstSegment.size == 1) sharingFirstSegment else emptyList()
}

private fun hasFirstSegment(
    name: String?,
    text: String,
): Boolean = name?.startsWith(text + SEGMENT_SEPARATOR) == true

internal fun textMatcherOf(
    text: String,
    match: TextMatch,
): (String?) -> Boolean =
    when (match) {
        TextMatch.EXACT -> { subject -> subject == text }
        TextMatch.CONTAINS -> { subject -> subject?.contains(text) == true }
        TextMatch.REGEX -> regexMatcherOf(text)
    }

private fun regexMatcherOf(text: String): (String?) -> Boolean {
    val search = PatternSearch(Regex(text))
    return { subject -> subject?.let(search::isFoundIn) == true }
}
