package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.CLIPBOARD_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.HookCommand
import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS
import com.mitsinsar.cdb.protocol.request.MAX_TYPED_UNITS_PER_STEP
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowChange

// The agent's last check before it answers a timed-out wait can take two of its 5 s UI-thread timeouts (finding
// Compose's class loader, then reading the windows), so the answer may arrive up to 10 s after the wait's timeout.
internal const val WAIT_ANSWER_MARGIN_MS = 15_000L

// The agent answers a hook command within three of its 5 s UI-thread timeouts. Open finds Compose's class loader, finds
// its recomposer on first use, runs the handler, then settles (LONGEST_STEP_SETTLE_MS): 15.5 s at most. State starts no
// reader after its 10 s deadline, so its last reader ends by 15 s. With REQUEST_TIMEOUT_MS, 4.5 s are left to spare.
internal const val HOOK_ANSWER_MARGIN_MS = 10_000L

// Each input step sends its keys or wheel event on the UI thread, then waits at most LONGEST_STEP_SETTLE_MS for the app
// to settle. Sending one step's events takes milliseconds; this margin covers a busy UI thread.
internal const val INPUT_STEP_SENDING_MS = 100L

// A restoring paste waits for the clipboard at most four times: the snapshot, the write, the write again before
// putting the clipboard back, and the restore itself.
internal const val PASTE_CLIPBOARD_WAITS = 4
private const val PASTE_CHORD_STEPS = 1
private const val CLEARING_STEPS = 2
private const val TARGET_CLICK_STEPS = 1
private const val NO_STEPS = 0

@InternalCdbApi
fun readTimeoutOf(command: Command): Long = cappedSum(answerReadTimeout(command), targetWaitOf(command))

@InternalCdbApi
fun targetWaitOf(command: Command): Long =
    when (command) {
        is Command.Tap -> command.targetWaitMs
        is Command.DoubleTap -> command.targetWaitMs
        is Command.RightClick -> command.targetWaitMs
        is Command.Hover -> command.targetWaitMs
        is Command.LongPress -> command.targetWaitMs
        is Command.Drag -> command.targetWaitMs
        is Command.Scroll -> command.targetWaitMs
        is Command.Type -> command.targetWaitMs
        is Command.Key -> command.targetWaitMs
        is Command.Paste -> command.targetWaitMs
        else -> NO_TARGET_WAIT_MS
    }

private fun answerReadTimeout(command: Command): Long =
    when (command) {
        is Command.Wait -> cappedSum(command.timeoutMs, WAIT_ANSWER_MARGIN_MS)
        is Command.Type -> inputReadTimeout(typingStepCount(command))
        is Command.Key -> inputReadTimeout(command.keys.size + targetClickSteps(command.target))
        is Command.Paste -> pasteReadTimeout(command)
        is Command.LongPress -> cappedSum(REQUEST_TIMEOUT_MS, command.holdMs)
        is Command.Scroll -> inputReadTimeout(command.steps)
        is Command.ScrollUntil -> cappedSum(command.timeoutMs, WAIT_ANSWER_MARGIN_MS)
        is Command.Drag -> cappedSum(REQUEST_TIMEOUT_MS, command.durationMs)
        is Command.ChangeWindow -> windowReadTimeout(command.change)
        is HookCommand -> cappedSum(REQUEST_TIMEOUT_MS, HOOK_ANSWER_MARGIN_MS)
        else -> REQUEST_TIMEOUT_MS
    }

private fun windowReadTimeout(change: WindowChange): Long =
    if (change is WindowChange.Close) cappedSum(change.timeoutMs, WAIT_ANSWER_MARGIN_MS) else REQUEST_TIMEOUT_MS

private fun cappedSum(
    millis: Long,
    extraMillis: Long,
): Long {
    if (millis > Long.MAX_VALUE - extraMillis) return Long.MAX_VALUE
    return millis + extraMillis
}

private fun inputReadTimeout(stepCount: Int): Long =
    REQUEST_TIMEOUT_MS + stepCount * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS)

private fun pasteReadTimeout(paste: Command.Paste): Long =
    inputReadTimeout(PASTE_CHORD_STEPS + targetClickSteps(paste.target)) + PASTE_CLIPBOARD_WAITS * CLIPBOARD_TIMEOUT_MS

private fun typingStepCount(type: Command.Type): Int {
    val clearingSteps = if (type.clear) CLEARING_STEPS else NO_STEPS
    return typedChunkCount(type.text) + clearingSteps + targetClickSteps(type.target)
}

// A chunk can end one unit early to keep a surrogate pair whole; the margin per step covers those few extra chunks.
private fun typedChunkCount(text: String): Int = (text.length + MAX_TYPED_UNITS_PER_STEP - 1) / MAX_TYPED_UNITS_PER_STEP

private fun targetClickSteps(target: TapTarget?): Int = if (target == null) NO_STEPS else TARGET_CLICK_STEPS
