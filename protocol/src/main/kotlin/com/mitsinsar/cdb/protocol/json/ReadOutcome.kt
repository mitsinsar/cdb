package com.mitsinsar.cdb.protocol.json

internal sealed interface ReadOutcome<out T> {
    data class Read<T>(
        val value: T,
    ) : ReadOutcome<T>

    data class Failed(
        val reason: String,
        val offset: Int,
    ) : ReadOutcome<Nothing>
}

internal inline fun <T> ReadOutcome<T>.valueOrElse(onFailed: (ReadOutcome.Failed) -> Nothing): T =
    when (this) {
        is ReadOutcome.Read -> value
        is ReadOutcome.Failed -> onFailed(this)
    }
