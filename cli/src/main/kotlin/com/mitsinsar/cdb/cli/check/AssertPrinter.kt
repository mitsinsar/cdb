package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.AssertText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.text.draftText
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun assertedText(
    target: TargetDraft,
    check: ElementCheck,
    result: CommandResult.Asserted,
): String {
    val subject = result.node?.let(::roleAndName) ?: draftText(target)
    return AssertText.asserted(subject, check)
}
