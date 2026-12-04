package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.dialog.FileDialogNames
import com.mitsinsar.cdb.cli.text.sentenceStart
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind

internal data class RefusedApp(
    val app: PortFile,
    val dialogNames: FileDialogNames,
)

internal object WindowRefusalText {
    fun refusal(
        refused: CommandResult.WindowRefused,
        change: WindowChange,
        refusedApp: RefusedApp,
    ): String {
        val window = refused.window
        val subject = windowSubject(window, refusedApp.app)
        return when (refused.reason) {
            WindowRefusal.NOT_A_FRAME -> notAFrame(window, subject, change)
            WindowRefusal.STATE_NOT_SUPPORTED -> stateNotSupported(subject)
            WindowRefusal.NOT_FOCUSABLE -> notFocusable(window, subject)
            WindowRefusal.FILE_DIALOG -> refusedApp.dialogNames.hint(window.title)
            WindowRefusal.UNKNOWN -> unknownReason(subject)
        }
    }

    private fun notAFrame(
        window: WindowInfo,
        subject: String,
        change: WindowChange,
    ): String {
        val subjectStart = sentenceStart(subject)
        val refusal = "$subjectStart is ${kindPhrase(window.kind)}, and only frames can be minimised or restored."
        val owner = window.ownerIndex ?: return refusal
        return "$refusal ${verbFor(change)} window $owner, which owns it."
    }

    private fun stateNotSupported(subject: String): String =
        "This system does not let Java minimise windows, so $subject was left as it was."

    private fun notFocusable(
        window: WindowInfo,
        subject: String,
    ): String = "${sentenceStart(subject)} is ${kindPhrase(window.kind)} that cannot take keyboard focus."

    private fun unknownReason(subject: String): String =
        "${sentenceStart(subject)} cannot take that change, for a reason this cdb does not know. " +
            "Check that cdb and the agent are the same version."

    private fun verbFor(change: WindowChange): String = if (change == WindowChange.Restore) "Restore" else "Minimise"

    private fun kindPhrase(kind: WindowKind): String =
        when (kind) {
            WindowKind.FRAME -> "a frame"
            WindowKind.DIALOG -> "a dialog"
            WindowKind.WINDOW -> "a popup"
            WindowKind.UNKNOWN -> "a window of a kind this cdb does not know"
        }
}
