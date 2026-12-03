package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal data class WaitSnapshot(
    val windows: List<WindowTree>,
    val isComplete: Boolean,
    val edtNanos: Long,
)

internal sealed interface WaitCheck {
    data class Read(
        val snapshot: WaitSnapshot,
    ) : WaitCheck

    data class Unchanged(
        val edtNanos: Long,
    ) : WaitCheck

    data class IdleRead(
        val isIdle: Boolean,
        val edtNanos: Long,
    ) : WaitCheck

    data object UiNotStarted : WaitCheck

    data object ComposeNotSeen : WaitCheck

    data class Failed(
        val error: AgentError,
    ) : WaitCheck
}
