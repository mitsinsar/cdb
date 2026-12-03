package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class TreeWaitCheckerTest {
    private val mainWindow = listOf(ShowingWindow("main", "Main"))
    private val savedTree =
        WindowRead.Windows(
            listOf(windowOf(namedNode("Saved"))),
            hasTestTags = true,
            isComplete = true,
            isFocusBeingAnnounced = false,
        )
    private val windowReader = FakeWindowReader(mainWindow, savedTree)
    private val clock = FakeWaitClock()

    private fun checkerFor(
        condition: WaitCondition,
        changeCounts: List<Long?>,
    ): TreeWaitChecker {
        val remaining = changeCounts.toMutableList()
        val recomposers =
            RecomposerState {
                val changeCount = if (remaining.size > 1) remaining.removeAt(0) else remaining.first()
                changeCount?.let { count -> RecomposerRead.Read(RecomposerReading(count, isIdle = true)) }
                    ?: RecomposerRead.Unavailable
            }
        return TreeWaitChecker(waitCommandOf(condition), WaitSources(windowReader, recomposers, clock))
    }

    private val appearsSaved = WaitCondition.Appears(textTarget("Saved"))

    @Test
    fun `walks on the first check even when nothing has recomposed`() {
        val check = checkerFor(appearsSaved, listOf(1L)).check()

        assertInstanceOf(WaitCheck.Read::class.java, check)
        assertEquals(listOf<WalkPolicy>(WalkPolicy.Always), windowReader.policies)
    }

    @Test
    fun `counts a read taken while compose announces a focus change as incomplete`() {
        windowReader.read = savedTree.copy(isFocusBeingAnnounced = true)

        val check = checkerFor(appearsSaved, listOf(1L)).check()

        assertEquals(false, (check as? WaitCheck.Read)?.snapshot?.isComplete)
    }

    @Test
    fun `skips the walk when nothing recomposed and no window opened or closed`() {
        val checker = checkerFor(appearsSaved, listOf(1L, 1L))
        checker.check()

        val check = checker.check()

        assertInstanceOf(WaitCheck.Unchanged::class.java, check)
        assertEquals(WalkPolicy.UnlessWindowsAre(mainWindow), windowReader.policies.last())
    }

    @Test
    fun `walks again once the last walk is older than the longest skip`() {
        val checker = checkerFor(appearsSaved, listOf(1L))
        checker.check()
        clock.sleep(MAX_SKIP_MS * MILLIS)

        checker.check()

        assertEquals(WalkPolicy.Always, windowReader.policies.last())
    }

    @Test
    fun `walks again when the change count moved`() {
        val checker = checkerFor(appearsSaved, listOf(1L, 2L))
        checker.check()

        checker.check()

        assertEquals(WalkPolicy.Always, windowReader.policies.last())
    }

    @Test
    fun `walks every time when the change count cannot be read`() {
        val checker = checkerFor(appearsSaved, listOf(null))
        checker.check()

        checker.check()

        assertEquals(listOf<WalkPolicy>(WalkPolicy.Always, WalkPolicy.Always), windowReader.policies)
    }

    @Test
    fun `walks again after a cut-short tree`() {
        windowReader.read = savedTree.copy(isComplete = false)
        val checker = checkerFor(appearsSaved, listOf(1L))
        checker.check()

        checker.check()

        assertEquals(WalkPolicy.Always, windowReader.policies.last())
    }

    @Test
    fun `counts a missing window as gone`() {
        windowReader.read = WindowRead.NoWindowMatches(listOf("Main"))

        val check = checkerFor(WaitCondition.Gone(textTarget("Saved")), listOf(1L)).check()

        assertEquals(WaitCheck.Read(WaitSnapshot(emptyList(), isComplete = true, edtNanos = 0L)), check)
    }

    @Test
    fun `keeps waiting for a missing window to appear`() {
        windowReader.read = WindowRead.NoWindowMatches(listOf("Main"))

        val check = checkerFor(appearsSaved, listOf(1L)).check()

        assertEquals(WaitCheck.Read(WaitSnapshot(emptyList(), isComplete = false, edtNanos = 0L)), check)
    }

    private fun waitCommandOf(condition: WaitCondition) =
        Command.Wait(condition, window = null, timeoutMs = 1_000L, pollMs = 100L, quietForMs = 0L)
}

private class FakeWindowReader(
    private val windows: List<ShowingWindow>,
    var read: WindowRead,
) : WaitWindowReader {
    val policies = mutableListOf<WalkPolicy>()

    override fun read(
        selector: WindowSelector?,
        policy: WalkPolicy,
    ): WindowCheck {
        policies += policy
        if (policy == WalkPolicy.UnlessWindowsAre(windows)) return WindowCheck.Unchanged(edtNanos = 0L)
        return WindowCheck.Walked(windows, read, edtNanos = 0L)
    }
}
