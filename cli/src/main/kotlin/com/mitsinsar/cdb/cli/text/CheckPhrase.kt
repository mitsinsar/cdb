package com.mitsinsar.cdb.cli.text

import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.NodeState

internal fun expectedPhrase(check: ElementCheck): String =
    when (check) {
        ElementCheck.Exists -> "to exist"
        ElementCheck.Gone -> "to be gone"
        is ElementCheck.HasValue -> "to have ${valueDescription(check)}"
        is ElementCheck.HasState -> "to be ${stateWord(check)}"
    }

internal fun holdsPhrase(check: ElementCheck): String =
    when (check) {
        ElementCheck.Exists -> "exists"
        ElementCheck.Gone -> "is gone"
        is ElementCheck.HasValue -> "has ${valueDescription(check)}"
        is ElementCheck.HasState -> "is ${stateWord(check)}"
    }

internal fun stateWord(check: ElementCheck.HasState): String =
    when (check.state) {
        NodeState.ENABLED -> if (check.isExpected) "enabled" else "disabled"
        NodeState.CHECKED -> if (check.isExpected) "checked" else "unchecked"
        NodeState.UNCHECKED -> withNot(check.isExpected, "unchecked")
        NodeState.MIXED -> withNot(check.isExpected, "mixed")
        NodeState.FOCUSED -> withNot(check.isExpected, "focused")
        NodeState.SELECTED -> withNot(check.isExpected, "selected")
        NodeState.SHOWING -> withNot(check.isExpected, "showing")
        NodeState.SCROLLED_OUT -> withNot(check.isExpected, "scrolled out")
        NodeState.IN_MENU_BAR -> withNot(check.isExpected, "in the menu bar")
    }

private fun withNot(
    isExpected: Boolean,
    word: String,
): String = if (isExpected) word else "not $word"

private fun valueDescription(check: ElementCheck.HasValue): String =
    when (check.match) {
        TextMatch.EXACT -> "value ${quoted(check.text)}"
        TextMatch.CONTAINS -> "a value containing ${quoted(check.text)}"
        TextMatch.REGEX -> "a value ${patternSelector(check.text)}"
    }
