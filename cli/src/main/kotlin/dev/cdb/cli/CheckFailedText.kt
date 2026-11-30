package dev.cdb.cli

import dev.cdb.cli.text.expectedPhrase
import dev.cdb.cli.text.quoted
import dev.cdb.cli.text.roleAndName
import dev.cdb.cli.text.stateWord
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.tree.UiNode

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
