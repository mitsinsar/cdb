package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError

internal fun interface WaitWindowReader {
    fun read(
        selector: WindowSelector?,
        policy: WalkPolicy,
    ): WindowCheck
}

internal data class ShowingWindow(
    val window: Any,
    val title: String,
)

internal sealed interface WalkPolicy {
    data object Always : WalkPolicy

    data class UnlessWindowsAre(
        val windows: List<ShowingWindow>,
    ) : WalkPolicy
}

internal sealed interface WindowCheck {
    data class Unchanged(
        val edtNanos: Long,
    ) : WindowCheck

    data class Walked(
        val windows: List<ShowingWindow>,
        val read: WindowRead,
        val edtNanos: Long,
    ) : WindowCheck

    data class Failed(
        val error: AgentError,
    ) : WindowCheck
}
