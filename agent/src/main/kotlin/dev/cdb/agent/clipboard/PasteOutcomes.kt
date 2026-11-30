package dev.cdb.agent.clipboard

import dev.cdb.agent.internalErrorOf
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome
import java.awt.datatransfer.Transferable

private const val WRITE_WAITS_BEFORE_GIVING_UP = 2
private const val NO_RESTORE_HINT = "pass --no-restore to paste without putting the clipboard back"

internal sealed interface SnapshotTaken {
    data class Held(
        val contents: Transferable,
    ) : SnapshotTaken

    data class Refused(
        val error: AgentError,
    ) : SnapshotTaken
}

internal sealed interface Restore {
    data class Attempted(
        val call: ClipboardCall<Unit>,
    ) : Restore

    data object WriteUnsettled : Restore
}

// Once the pasted text is on the clipboard, a failure's message may quote it, so only the error's class is reported.
internal class PasteOutcomes(
    private val access: ClipboardAccess,
) {
    fun snapshotTakenBy(call: ClipboardCall<SnapshotResult>): SnapshotTaken =
        when (call) {
            is ClipboardCall.Done -> snapshotTakenFrom(call.value)
            ClipboardCall.TimedOut -> SnapshotTaken.Refused(AgentError.Timeout(access.timeoutMessage))
            is ClipboardCall.Failed -> SnapshotTaken.Refused(internalErrorOf(call.error))
        }

    fun outcomeAfterRestore(
        pasted: Outcome,
        restore: Restore,
    ): Outcome =
        when (restore) {
            Restore.WriteUnsettled -> Outcome.Failure(writeUnsettled())
            is Restore.Attempted -> outcomeAfterAttempt(pasted, restore.call)
        }

    fun writeFailed(error: Throwable): AgentError =
        AgentError.Internal("Putting the text on the clipboard failed: ${error.javaClass.name}")

    private fun outcomeAfterAttempt(
        pasted: Outcome,
        restored: ClipboardCall<Unit>,
    ): Outcome =
        when (restored) {
            is ClipboardCall.Done -> pasted
            ClipboardCall.TimedOut -> Outcome.Failure(notRestored(pasted, access.timeoutMessage))
            is ClipboardCall.Failed -> Outcome.Failure(notRestored(pasted, restored.error.javaClass.name))
        }

    private fun writeUnsettled(): AgentError {
        val waitedMs = access.timeoutMs * WRITE_WAITS_BEFORE_GIVING_UP
        return AgentError.Internal(
            "The clipboard did not take the text within $waitedMs ms, so it was not put back; " +
                "it may now hold the pasted text. Check the clipboard before pasting anywhere else",
        )
    }

    private fun snapshotTakenFrom(result: SnapshotResult): SnapshotTaken =
        when (result) {
            is SnapshotResult.Held -> SnapshotTaken.Held(result.contents)
            is SnapshotResult.Unreadable -> refused(unreadableMessage(result))
            is SnapshotResult.TooLarge -> refused(tooLargeMessage(result))
        }

    private fun refused(message: String): SnapshotTaken = SnapshotTaken.Refused(AgentError.BadRequest(message))

    private fun unreadableMessage(result: SnapshotResult.Unreadable): String =
        "The clipboard holds data that cannot be read to put it back (${result.flavor}); $NO_RESTORE_HINT"

    private fun tooLargeMessage(result: SnapshotResult.TooLarge): String =
        "The clipboard holds at least ${result.bytes} bytes; at most $CLIPBOARD_SNAPSHOT_MAX_BYTES can be put back. " +
            NO_RESTORE_HINT.replaceFirstChar(Char::uppercase)

    private fun notRestored(
        pasted: Outcome,
        reason: String,
    ): AgentError {
        val pasteState = if (pasted is Outcome.Success) "The text was pasted" else "The text was not pasted"
        return AgentError.Internal("$pasteState, but the clipboard could not be put back: $reason")
    }
}
