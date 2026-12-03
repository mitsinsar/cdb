package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.FlagNames
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.TapTarget

internal class AppMarks(
    val app: PortFile,
    private val load: () -> StoredMarks,
    private val names: FlagNames,
) {
    private val stored by lazy(LazyThreadSafetyMode.NONE) { load() }

    fun resolve(draft: TargetDraft): TargetResolution =
        when (draft) {
            is TargetDraft.Given -> TargetResolution.Resolved(draft.target)
            is TargetDraft.Numbered -> targetResolutionOf(resolveNumber(draft.number))
        }

    fun resolveNumber(number: Int): MarkResolution =
        when (val marks = stored) {
            is StoredMarks.Found -> resolveIn(marks.marks, number)
            StoredMarks.None -> refused(MarkText.noNumbers(appLabel(), names.retakeMarks))
            is StoredMarks.Unreadable -> refused(MarkText.unreadable(appLabel(), marks.location, marks.reason))
        }

    private fun resolveIn(
        marks: MarkSet,
        number: Int,
    ): MarkResolution {
        val mark = marks.marks.firstOrNull { candidate -> candidate.number == number }
        if (mark == null) return refused(MarkText.notInSet(number, appLabel(), marks.marks.lastOrNull()?.number))
        return MarkResolution.Found(TapTarget.ByMark(mark.number, mark.element))
    }

    private fun appLabel(): String = CliText.appLabel(app.name, app.pid)

    private fun refused(message: String): MarkResolution =
        MarkResolution.Refused(CommandFailure(ExitCode.BAD_USAGE, message))
}

private fun targetResolutionOf(mark: MarkResolution): TargetResolution =
    when (mark) {
        is MarkResolution.Found -> TargetResolution.Resolved(mark.mark)
        is MarkResolution.Refused -> TargetResolution.Refused(mark.failure)
    }
