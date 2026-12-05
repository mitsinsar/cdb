package com.mitsinsar.cdb.agent.clipboard

import com.mitsinsar.cdb.agent.input.FocusFinder
import com.mitsinsar.cdb.agent.input.FocusLookup
import com.mitsinsar.cdb.agent.input.FocusRequest
import com.mitsinsar.cdb.agent.input.KeySender
import com.mitsinsar.cdb.agent.input.KeySteps
import com.mitsinsar.cdb.agent.input.KeysSent
import com.mitsinsar.cdb.agent.input.MAX_TYPE_UNITS
import com.mitsinsar.cdb.agent.input.TargetWaitRequest
import com.mitsinsar.cdb.agent.input.pressStep
import com.mitsinsar.cdb.agent.input.tooLongMessage
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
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
        val targetWait = TargetWaitRequest(paste.targetWaitMs, client)
        val focusRequest =
            FocusRequest(paste.target, paste.window, NO_FOCUS_TO_PASTE_MESSAGE, targetWait, paste.scrollIntoView)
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
        val pressChord = pressStep { keys.keySender.press(job.focus.component, keys.chord) }
        return when (val sent = keys.keySteps.send(listOf(pressChord), job.client)) {
            KeysSent.All -> Outcome.Success(pastedResult(job))
            is KeysSent.Stopped -> Outcome.Failure(sent.error)
        }
    }

    private fun pastedResult(job: PasteJob): CommandResult =
        CommandResult.Pasted(
            job.focus.node,
            job.paste.text.codePointCount(0, job.paste.text.length),
            job.focus.scrolledSteps,
        )

    private data class PasteJob(
        val paste: Command.Paste,
        val focus: FocusLookup.Found,
        val client: ClientLink,
    )
}
