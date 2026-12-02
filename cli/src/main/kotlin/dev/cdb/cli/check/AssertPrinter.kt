package dev.cdb.cli.check

import dev.cdb.cli.AssertText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.text.draftText
import dev.cdb.cli.text.roleAndName
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.response.CommandResult

internal fun assertedText(
    target: TargetDraft,
    check: ElementCheck,
    result: CommandResult.Asserted,
): String {
    val subject = result.node?.let(::roleAndName) ?: draftText(target)
    return AssertText.asserted(subject, check)
}
