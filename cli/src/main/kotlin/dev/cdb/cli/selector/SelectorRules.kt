package dev.cdb.cli.selector

import dev.cdb.protocol.request.patternProblem

internal fun selectorProblem(
    selector: ElementSelector,
    names: SelectorNames,
): String? {
    val hasText = selector.text != null
    if (selector.isSubstringMatch && !hasText) return SelectorText.containsNeedsText(names)
    if (selector.isRegex && !hasText) return SelectorText.regexNeedsText(names)
    if (selector.isSubstringMatch && selector.isRegex) return SelectorText.containsWithRegex(names)
    val pattern = selector.text?.takeIf { selector.isRegex } ?: return null
    return patternProblem(pattern)?.let { problem -> SelectorText.invalidPattern(names, problem) }
}
