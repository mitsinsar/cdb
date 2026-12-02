package dev.cdb.cli.marks

import dev.cdb.cli.CommandFailure
import dev.cdb.protocol.request.TapTarget

internal sealed interface TargetDraft {
    data class Given(
        val target: TapTarget,
    ) : TargetDraft

    data class Numbered(
        val number: Int,
    ) : TargetDraft
}

internal sealed interface TargetResolution {
    data class Resolved(
        val target: TapTarget,
    ) : TargetResolution

    data class Refused(
        val failure: CommandFailure,
    ) : TargetResolution
}

internal sealed interface MarkResolution {
    data class Found(
        val mark: TapTarget.ByMark,
    ) : MarkResolution

    data class Refused(
        val failure: CommandFailure,
    ) : MarkResolution
}
