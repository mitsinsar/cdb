package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.AwaitedText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.text.markText
import com.mitsinsar.cdb.cli.text.numberedElementText
import com.mitsinsar.cdb.cli.text.patternSelector
import com.mitsinsar.cdb.cli.text.pointText
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.cli.text.roleSelector
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.Point

internal fun draftedElement(target: TargetDraft): String =
    when (target) {
        is TargetDraft.Given -> awaitedElement(target.target)
        is TargetDraft.Numbered -> numberedElementText(target.number)
    }

private fun awaitedElement(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> awaitedText(target)
        is TapTarget.ByTag -> AwaitedText.tag(quoted(target.tag))
        is TapTarget.ByRole -> roleSelector(target.role)
        is TapTarget.At -> AwaitedText.point(pointText(Point(target.x, target.y)))
        is TapTarget.ByMark -> markText(target)
    }

private fun awaitedText(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> quoted(target.text)
        TextMatch.CONTAINS -> AwaitedText.containedText(quoted(target.text))
        TextMatch.REGEX -> patternSelector(target.text)
    }
