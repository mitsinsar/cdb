package dev.cdb.agent.input

internal fun interface PointerGesture {
    fun start(
        target: PointerTarget,
        events: PointerEvents,
    )
}
