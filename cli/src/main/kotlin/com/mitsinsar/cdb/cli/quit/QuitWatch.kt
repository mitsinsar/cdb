package com.mitsinsar.cdb.cli.quit

internal const val QUIT_POLL_MS = 250L
internal const val KEPT_RUNNING_AFTER_MS = 1_000L
internal const val POLL_READ_TIMEOUT_MS = 1_000L

internal sealed interface QuitSample {
    data object Exited : QuitSample

    data class Windows(
        val count: Int,
    ) : QuitSample

    data object AgentGone : QuitSample
}

internal sealed interface QuitWatchState {
    data class Waiting(
        val emptySinceMs: Long?,
    ) : QuitWatchState

    data object Exited : QuitWatchState

    data object KeptRunning : QuitWatchState
}

internal fun nextQuitState(
    state: QuitWatchState,
    sample: QuitSample,
    nowMs: Long,
): QuitWatchState =
    when (sample) {
        QuitSample.Exited -> QuitWatchState.Exited
        QuitSample.AgentGone -> state
        is QuitSample.Windows -> afterWindows(state, sample.count, nowMs)
    }

private fun afterWindows(
    state: QuitWatchState,
    windowCount: Int,
    nowMs: Long,
): QuitWatchState {
    if (state !is QuitWatchState.Waiting) return state
    if (windowCount > 0) return QuitWatchState.Waiting(emptySinceMs = null)
    val emptySinceMs = state.emptySinceMs ?: nowMs
    if (nowMs - emptySinceMs >= KEPT_RUNNING_AFTER_MS) return QuitWatchState.KeptRunning
    return QuitWatchState.Waiting(emptySinceMs)
}
