package com.mitsinsar.cdb.protocol.request

sealed interface WaitCondition {
    data class Appears(
        val target: TapTarget,
    ) : WaitCondition

    data class Gone(
        val target: TapTarget,
    ) : WaitCondition

    data class Changes(
        val target: TapTarget,
    ) : WaitCondition

    data class Holds(
        val target: TapTarget,
        val check: ElementCheck,
    ) : WaitCondition

    data object Idle : WaitCondition
}
