package dev.cdb.cli.check

import dev.cdb.cli.AssertText
import dev.cdb.cli.text.roleAndName
import dev.cdb.cli.text.targetText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

internal fun assertedText(
    assertion: Command.Assert,
    result: CommandResult.Asserted,
): String {
    val subject = result.node?.let(::roleAndName) ?: targetText(assertion.target)
    return AssertText.asserted(subject, assertion.check)
}
