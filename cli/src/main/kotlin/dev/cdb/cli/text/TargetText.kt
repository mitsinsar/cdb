package dev.cdb.cli.text

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.tree.Point

internal fun targetText(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> "text ${textSelector(target)}"
        is TapTarget.ByTag -> "tag ${quoted(target.tag)}"
        is TapTarget.ByRole -> "role ${quoted(target.role)}"
        is TapTarget.At -> pointText(Point(target.x, target.y))
    }

internal fun textSelector(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> quoted(target.text)
        TextMatch.CONTAINS -> "containing ${quoted(target.text)}"
        TextMatch.REGEX -> "matching ${quoted(target.text)}"
    }
