package dev.cdb.protocol.request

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

    data object Idle : WaitCondition
}
