package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.progress.ProgressHost
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val continueButton = TargetDraft.Given(TapTarget.ByText("Continue", TextMatch.EXACT, index = null))
private val doneTag = TargetDraft.Given(TapTarget.ByTag("done", index = null))

class TargetWaitProgressTest {
    private val written = mutableListOf<String>()
    private val host = TickingProgressHost()

    @Test
    fun `draws the waiting line when a wait above a second runs on a terminal`() {
        val progress = TargetWaitProgress(isStderrTerminal = true, host, written::add)

        progress.showWhile(listOf(continueButton), waitMs = 2_000) { host.tick(atMs = 1_000) }

        assertEquals("\rwaiting for \"Continue\"… 1s", written.first())
    }

    @Test
    fun `names both ends when waiting for a drag`() {
        val progress = TargetWaitProgress(isStderrTerminal = true, host, written::add)

        progress.showWhile(listOf(continueButton, doneTag), waitMs = 2_000) { host.tick(atMs = 1_000) }

        assertEquals("\rwaiting for \"Continue\" and an element tagged \"done\"… 1s", written.first())
    }

    @Test
    fun `clears the waiting line when the command runs past its wait`() {
        val progress = TargetWaitProgress(isStderrTerminal = true, host, written::add)
        val line = "waiting for \"Continue\"… 1s"

        progress.showWhile(listOf(continueButton), waitMs = 2_000) {
            host.tick(atMs = 1_000)
            host.tick(atMs = 3_000)
            host.tick(atMs = 4_000)
        }

        assertEquals(listOf("\r$line", "\r" + " ".repeat(line.length) + "\r"), written)
    }

    @Test
    fun `draws nothing when the wait is a second or less`() {
        val progress = TargetWaitProgress(isStderrTerminal = true, host, written::add)

        progress.showWhile(listOf(continueButton), waitMs = 1_000) { host.tick(atMs = 1_000) }

        assertEquals(listOf<String>(), written)
    }

    @Test
    fun `draws nothing when stderr is not a terminal`() {
        val progress = TargetWaitProgress(isStderrTerminal = false, host, written::add)

        progress.showWhile(listOf(continueButton), waitMs = 2_000) { host.tick(atMs = 1_000) }

        assertEquals(listOf<String>(), written)
    }
}

private class TickingProgressHost : ProgressHost {
    private var nowMs = 0L
    private var action: () -> Unit = {}

    override fun nowMs(): Long = nowMs

    override fun everySecond(action: () -> Unit): AutoCloseable {
        this.action = action
        return AutoCloseable { this.action = {} }
    }

    override fun onInterrupt(action: () -> Unit): AutoCloseable = AutoCloseable {}

    fun tick(atMs: Long) {
        nowMs = atMs
        action()
    }
}
