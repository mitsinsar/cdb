package com.mitsinsar.cdb.agent.input

internal fun interface PointerGesture {
    fun start(
        target: PointerTarget,
        events: PointerEvents,
    )
}

internal val POINT_ONLY_GESTURE = PointerGesture { _, _ -> }
