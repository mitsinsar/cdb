package dev.cdb.agent.wait

import dev.cdb.agent.tree.WindowRead
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WaitCondition

internal class TreeWaitChecker(
    private val command: Command.Wait,
    private val windowReader: WaitWindowReader,
    private val recomposerState: RecomposerState,
) : WaitChecker {
    private var lastWalk: LastWalk? = null

    override fun check(): WaitCheck {
        val changeCount = recomposerState.read()?.changeCount
        return when (val windowCheck = windowReader.read(command.window, walkPolicyFor(changeCount))) {
            is WindowCheck.Unchanged -> {
                WaitCheck.Unchanged(windowCheck.edtNanos)
            }

            is WindowCheck.Walked -> {
                val snapshot = snapshotOf(windowCheck)
                lastWalk = LastWalk(changeCount, windowCheck.windows, snapshot.isComplete)
                WaitCheck.Read(snapshot)
            }

            is WindowCheck.Failed -> {
                WaitCheck.Failed(windowCheck.error)
            }
        }
    }

    private fun walkPolicyFor(changeCount: Long?): WalkPolicy {
        val last = lastWalk ?: return WalkPolicy.Always
        val isUnchanged = changeCount != null && changeCount == last.changeCount && last.isComplete
        if (!isUnchanged) return WalkPolicy.Always
        return WalkPolicy.UnlessWindowsAre(last.windows)
    }

    private fun snapshotOf(walked: WindowCheck.Walked): WaitSnapshot =
        when (val read = walked.read) {
            is WindowRead.Windows -> WaitSnapshot(read.windows, read.isComplete, walked.edtNanos)
            is WindowRead.NoWindowMatches -> missingWindowSnapshot(walked.edtNanos)
        }

    // A window that is not open yet may still open, so only a "gone" wait can conclude from its absence.
    private fun missingWindowSnapshot(edtNanos: Long): WaitSnapshot =
        WaitSnapshot(emptyList(), isComplete = command.condition is WaitCondition.Gone, edtNanos = edtNanos)

    private class LastWalk(
        val changeCount: Long?,
        val windows: List<ShowingWindow>,
        val isComplete: Boolean,
    )
}
