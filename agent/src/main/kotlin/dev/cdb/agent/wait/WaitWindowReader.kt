package dev.cdb.agent.wait

import dev.cdb.agent.tree.WindowRead
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError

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
