package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.json.JsonValue

sealed interface AppState {
    val name: String

    data class Read(
        override val name: String,
        val value: JsonValue,
    ) : AppState

    data class Failed(
        override val name: String,
        val failure: StateFailure,
    ) : AppState
}

sealed interface StateFailure {
    data class Threw(
        val exception: String,
    ) : StateFailure

    data class TimedOut(
        val timeoutMs: Long,
    ) : StateFailure

    data class TooLarge(
        val maxValues: Int,
    ) : StateFailure

    data class TooDeep(
        val maxDepth: Int,
    ) : StateFailure

    data class TooLong(
        val maxCharacters: Int,
    ) : StateFailure
}
