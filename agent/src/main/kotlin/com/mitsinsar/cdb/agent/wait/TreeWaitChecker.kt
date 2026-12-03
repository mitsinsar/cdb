package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition
import java.util.concurrent.TimeUnit

internal const val MAX_SKIP_MS = 500L
private val maxSkipNanos = TimeUnit.MILLISECONDS.toNanos(MAX_SKIP_MS)

// The change count moves only when the recomposer applies a recomposition. Lazy layouts compose their items inside
// the measure pass (subcomposition), which it does not count, so a skip never lasts longer than MAX_SKIP_MS.
internal class TreeWaitChecker(
    private val command: Command.Wait,
    private val sources: WaitSources,
) : WaitChecker {
    private var lastWalk: LastWalk? = null

    override fun check(): WaitCheck {
        val changeCount = changeCountOf(sources.recomposerState.read())
        return when (val windowCheck = sources.windowReader.read(command.window, walkPolicyFor(changeCount))) {
            is WindowCheck.Unchanged -> {
                WaitCheck.Unchanged(windowCheck.edtNanos)
            }

            is WindowCheck.Walked -> {
                val snapshot = snapshotOf(windowCheck)
                lastWalk = skippableWalk(changeCount, windowCheck.windows, snapshot.isComplete)
                WaitCheck.Read(snapshot)
            }

            is WindowCheck.Failed -> {
                WaitCheck.Failed(windowCheck.error)
            }
        }
    }

    private fun changeCountOf(read: RecomposerRead): Long? =
        when (read) {
            is RecomposerRead.Read -> read.reading.changeCount
            RecomposerRead.NoComposeYet, RecomposerRead.Unavailable, is RecomposerRead.UiThreadTimedOut -> null
        }

    private fun walkPolicyFor(changeCount: Long?): WalkPolicy {
        val last = lastWalk ?: return WalkPolicy.Always
        val isUnchanged = changeCount != null && changeCount == last.changeCount
        val isRecent = sources.clock.nowNanos() - last.walkedAtNanos < maxSkipNanos
        if (!isUnchanged || !isRecent) return WalkPolicy.Always
        return WalkPolicy.UnlessWindowsAre(last.windows)
    }

    private fun skippableWalk(
        changeCount: Long?,
        windows: List<ShowingWindow>,
        isComplete: Boolean,
    ): LastWalk? {
        if (!isComplete) return null
        return LastWalk(changeCount, windows, sources.clock.nowNanos())
    }

    private fun snapshotOf(walked: WindowCheck.Walked): WaitSnapshot =
        when (val read = walked.read) {
            is WindowRead.Windows -> WaitSnapshot(read.windows, isWholeTree(read), walked.edtNanos)
            is WindowRead.NoWindowMatches -> missingWindowSnapshot(walked.edtNanos)
        }

    private fun isWholeTree(read: WindowRead.Windows): Boolean = read.isComplete && !read.isFocusBeingAnnounced

    // A window that is not open yet may still open, so only a "gone" wait can conclude from its absence.
    private fun missingWindowSnapshot(edtNanos: Long): WaitSnapshot =
        WaitSnapshot(emptyList(), isComplete = command.condition is WaitCondition.Gone, edtNanos = edtNanos)

    private class LastWalk(
        val changeCount: Long?,
        val windows: List<ShowingWindow>,
        val walkedAtNanos: Long,
    )
}
