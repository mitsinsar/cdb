package com.mitsinsar.cdb.agent.tree

import java.util.concurrent.TimeUnit

internal const val FOCUS_ANNOUNCEMENT_LIMIT_MS = 500L
private const val FOCUS_ANNOUNCEMENT_POLL_MS = 20L
private val focusAnnouncementLimitNanos = TimeUnit.MILLISECONDS.toNanos(FOCUS_ANNOUNCEMENT_LIMIT_MS)
private val focusAnnouncementPollNanos = TimeUnit.MILLISECONDS.toNanos(FOCUS_ANNOUNCEMENT_POLL_MS)

internal const val FOCUS_ANNOUNCEMENT_MESSAGE =
    "The app kept announcing a focus change to screen readers for $FOCUS_ANNOUNCEMENT_LIMIT_MS ms, " +
        "so only the focused element could be read. Retry"

// Compose starts announcing a focus change a little after the change itself, so only a read can tell that it fell
// inside the announcement. Such a read is taken again once the announcement may have ended.
internal class FocusAnnouncementRetry(
    private val nanoTime: () -> Long,
    private val sleepNanos: (Long) -> Unit,
) {
    fun <T> readAfterAnnouncement(
        read: () -> T,
        isDuringAnnouncement: (T) -> Boolean,
    ): T {
        val deadlineNanos = nanoTime() + focusAnnouncementLimitNanos
        var result = read()
        while (isDuringAnnouncement(result) && nanoTime() - deadlineNanos < 0) {
            sleepNanos(focusAnnouncementPollNanos)
            result = read()
        }
        return result
    }
}
