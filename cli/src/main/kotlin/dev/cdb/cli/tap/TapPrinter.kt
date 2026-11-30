package dev.cdb.cli.tap

import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.cli.gesture.gestureText
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult

internal fun tappedText(
    result: CommandResult.Tapped,
    target: TapTarget,
): String = gestureText(TAP_KIND.pastTense, result.node, target)
