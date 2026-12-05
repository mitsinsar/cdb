package com.mitsinsar.cdb.cli.quit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QuitWatchTest {
    private val waiting = QuitWatchState.Waiting(emptySinceMs = null)

    @Test
    fun `starts counting when the first sample has no window`() {
        val state = nextQuitState(waiting, QuitSample.Windows(count = 0), nowMs = 250L)

        assertEquals(QuitWatchState.Waiting(emptySinceMs = 250L), state)
    }

    @Test
    fun `reports kept running once the windows stayed gone long enough`() {
        val state = nextQuitState(QuitWatchState.Waiting(250L), QuitSample.Windows(count = 0), nowMs = 1_250L)

        assertEquals(QuitWatchState.KeptRunning, state)
    }

    @Test
    fun `forgets the empty time when a window shows`() {
        val state = nextQuitState(QuitWatchState.Waiting(250L), QuitSample.Windows(count = 1), nowMs = 500L)

        assertEquals(waiting, state)
    }

    @Test
    fun `keeps the state when the agent stops answering`() {
        val state = nextQuitState(QuitWatchState.Waiting(250L), QuitSample.AgentGone, nowMs = 2_000L)

        assertEquals(QuitWatchState.Waiting(250L), state)
    }

    @Test
    fun `reports exited when the process is gone`() {
        assertEquals(QuitWatchState.Exited, nextQuitState(waiting, QuitSample.Exited, nowMs = 250L))
    }
}
