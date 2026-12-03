package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.PatternSearch
import com.mitsinsar.cdb.protocol.request.TextMatch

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
