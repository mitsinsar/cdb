package com.mitsinsar.cdb.cli.text

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.Point

internal fun targetText(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> "text ${textSelector(target)}"
        is TapTarget.ByTag -> "tag ${quoted(target.tag)}"
        is TapTarget.ByRole -> roleSelector(target.role)
        is TapTarget.At -> pointText(Point(target.x, target.y))
        is TapTarget.ByMark -> markText(target)
    }

internal fun draftText(target: TargetDraft): String =
    when (target) {
        is TargetDraft.Given -> targetText(target.target)
        is TargetDraft.Numbered -> numberedElementText(target.number)
    }

internal fun markText(target: TapTarget.ByMark): String =
    "${numberedElementText(target.number)} (${roleAndName(target.element.role, target.element.name)})"

internal fun numberedElementText(number: Int): String = "element $number"

internal fun textSelector(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> quoted(target.text)
        TextMatch.CONTAINS -> "containing ${quoted(target.text)}"
        TextMatch.REGEX -> patternSelector(target.text)
    }

internal fun roleSelector(role: String): String = "role ${quoted(role)}"

internal fun patternSelector(pattern: String): String = "matching ${quoted(pattern)}"
