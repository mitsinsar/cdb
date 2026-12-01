package dev.cdb.cli.marks

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.FlagNames
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.TapTarget

internal class AppMarks(
    private val app: PortFile,
    private val load: () -> StoredMarks,
    private val names: FlagNames,
) {
    private val stored by lazy(LazyThreadSafetyMode.NONE) { load() }

    fun resolve(draft: TargetDraft): TargetResolution =
        when (draft) {
            is TargetDraft.Given -> TargetResolution.Resolved(draft.target)
            is TargetDraft.Numbered -> resolveNumber(draft.number)
        }

    private fun resolveNumber(number: Int): TargetResolution =
        when (val marks = stored) {
            is StoredMarks.Found -> resolveIn(marks.marks, number)
            StoredMarks.None -> refused(MarkText.noNumbers(appLabel(), names.retakeMarks))
            is StoredMarks.Unreadable -> refused(MarkText.unreadable(appLabel(), marks.location, marks.reason))
        }

    private fun resolveIn(
        marks: MarkSet,
        number: Int,
    ): TargetResolution {
        val mark = marks.marks.firstOrNull { candidate -> candidate.number == number }
        if (mark == null) return refused(MarkText.notInSet(number, appLabel(), marks.marks.lastOrNull()?.number))
        return TargetResolution.Resolved(TapTarget.ByMark(mark.number, mark.element))
    }

    private fun appLabel(): String = CliText.appLabel(app.name, app.pid)

    private fun refused(message: String): TargetResolution =
        TargetResolution.Refused(CommandFailure(ExitCode.BAD_USAGE, message))
}
