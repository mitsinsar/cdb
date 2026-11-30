package dev.cdb.agent.clipboard

import dev.cdb.agent.input.FocusFinder
import dev.cdb.agent.input.FocusLookup
import dev.cdb.agent.input.FocusRequest
import dev.cdb.agent.input.KeySender
import dev.cdb.agent.input.KeyStep
import dev.cdb.agent.input.KeySteps
import dev.cdb.agent.input.KeysSent
import dev.cdb.agent.input.MAX_TYPE_UNITS
import dev.cdb.agent.input.tooLongMessage
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable

internal const val NO_FOCUS_TO_PASTE_MESSAGE = "No element has keyboard focus; name an element to paste into"

internal data class PasteKeys(
    val keySteps: KeySteps,
    val keySender: KeySender,
    val chord: KeyPress,
)

internal class PasteCommand(
    private val focusFinder: FocusFinder,
    private val keys: PasteKeys,
    private val access: ClipboardAccess,
) : CommandHandler {
    private val outcomes = PasteOutcomes(access)

    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val paste = command as Command.Paste
        if (paste.text.length > MAX_TYPE_UNITS) {
            return Outcome.Failure(AgentError.BadRequest(tooLongMessage(paste.text)))
        }
        val focusRequest = FocusRequest(paste.target, paste.window, NO_FOCUS_TO_PASTE_MESSAGE)
        return when (val focus = focusFinder.find(focusRequest)) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> pasteFocused(PasteJob(paste, focus, client))
        }
    }

    private fun pasteFocused(job: PasteJob): Outcome {
        if (!job.paste.restore) return pasteAfterWrite(job, startWriting(job))
        return when (val snapshot = outcomes.snapshotTakenBy(access.call(::readSnapshot))) {
            is SnapshotTaken.Held -> pasteThenRestore(job, snapshot.contents)
            is SnapshotTaken.Refused -> Outcome.Failure(snapshot.error)
        }
    }

    private fun readSnapshot(clipboard: SystemClipboard): SnapshotResult =
        snapshotOf(clipboard.contents(), CLIPBOARD_SNAPSHOT_MAX_BYTES)

    private fun pasteThenRestore(
        job: PasteJob,
        held: Transferable,
    ): Outcome {
        val write = startWriting(job)
        val pasted = runCatching { pasteAfterWrite(job, write) }
        val restored = restoreAfter(write, held)
        return outcomes.outcomeAfterRestore(pasted.getOrThrow(), restored)
    }

    private fun startWriting(job: PasteJob): PendingCall<Unit> =
        access.start { clipboard -> clipboard.replace(StringSelection(job.paste.text)) }

    // A write that timed out may still land, so a restore sent before it settles could be overwritten by the text.
    private fun restoreAfter(
        write: PendingCall<Unit>,
        held: Transferable,
    ): Restore {
        if (write.await() == ClipboardCall.TimedOut) return Restore.WriteUnsettled(write.timedOutMs)
        return Restore.Attempted(access.call { clipboard -> clipboard.replace(held) })
    }

    private fun pasteAfterWrite(
        job: PasteJob,
        write: PendingCall<Unit>,
    ): Outcome =
        when (val written = write.await()) {
            is ClipboardCall.Done -> pressPasteChord(job)
            ClipboardCall.TimedOut -> Outcome.Failure(AgentError.Timeout(access.timeoutMessage))
            is ClipboardCall.Failed -> Outcome.Failure(clipboardWriteFailed(written.error))
        }

    private fun pressPasteChord(job: PasteJob): Outcome {
        val pressChord: KeyStep = { component -> keys.keySender.press(component, keys.chord) }
        return when (val sent = keys.keySteps.send(job.focus.component, listOf(pressChord), job.client)) {
            KeysSent.All -> Outcome.Success(pastedResult(job))
            is KeysSent.Stopped -> Outcome.Failure(sent.error)
        }
    }

    private fun pastedResult(job: PasteJob): CommandResult =
        CommandResult.Pasted(job.focus.node, job.paste.text.codePointCount(0, job.paste.text.length))

    private data class PasteJob(
        val paste: Command.Paste,
        val focus: FocusLookup.Found,
        val client: ClientLink,
    )
}
