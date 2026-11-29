package dev.cdb.agent.wait

import dev.cdb.agent.tree.namedNode
import dev.cdb.agent.tree.windowOf
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WaitCondition

internal const val MILLIS = 1_000_000L

internal fun textTarget(
    text: String,
    index: Int? = null,
): TapTarget = TapTarget.ByText(text, TextMatch.EXACT, index)

internal fun snapshotOf(
    vararg names: String,
    isComplete: Boolean = true,
    edtNanos: Long = 0L,
): WaitSnapshot =
    WaitSnapshot(listOf(windowOf(*names.map { name -> namedNode(name) }.toTypedArray())), isComplete, edtNanos)

internal fun requestOf(
    condition: WaitCondition,
    timeoutMillis: Long = 1_000L,
    pollMillis: Long = 100L,
): WaitRequest = WaitRequest(condition, timeoutMillis * MILLIS, pollMillis * MILLIS, 0L)

internal class FakeWaitClock : WaitClock {
    var nanos: Long = 0L
    val sleeps = mutableListOf<Long>()

    override fun nowNanos(): Long = nanos

    fun sleep(sleepNanos: Long) {
        sleeps += sleepNanos
        nanos += sleepNanos
    }
}
