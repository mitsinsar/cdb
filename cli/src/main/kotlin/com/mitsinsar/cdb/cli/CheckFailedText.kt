package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.expectedPhrase
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.cli.text.stateWord
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun describeCheckFailed(
    appLabel: String,
    error: AgentError.CheckFailed,
): String {
    val expectation = "Expected ${roleAndName(error.node)} in $appLabel ${expectedPhrase(error.check)}"
    return expectation + foundInstead(error.check, error.node)
}

private fun foundInstead(
    check: ElementCheck,
    node: UiNode,
): String =
    when (check) {
        ElementCheck.Exists -> ""
        ElementCheck.Gone -> ", but it is still there"
        is ElementCheck.HasValue -> foundValue(node.value)
        is ElementCheck.HasState -> ", but it is ${stateWord(check.copy(isExpected = !check.isExpected))}"
    }

private fun foundValue(value: String?): String {
    if (value == null) return ", but it has no value"
    return ", found ${quoted(value)}"
}
