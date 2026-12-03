package com.mitsinsar.cdb.mcp.tools.cdb

internal sealed interface ArgumentRead<out T> {
    data class Read<out T>(
        val value: T,
    ) : ArgumentRead<T>

    data class Invalid(
        val message: String,
    ) : ArgumentRead<Nothing>
}

internal fun <T, R> ArgumentRead<T>.flatMap(transform: (T) -> ArgumentRead<R>): ArgumentRead<R> =
    when (this) {
        is ArgumentRead.Read -> transform(value)
        is ArgumentRead.Invalid -> this
    }

internal fun <T, R> ArgumentRead<T>.map(transform: (T) -> R): ArgumentRead<R> =
    flatMap { value -> ArgumentRead.Read(transform(value)) }

internal fun <T> ArgumentRead<T>.refusedWhen(
    problem: String,
    isRefused: (T) -> Boolean,
): ArgumentRead<T> {
    if (this is ArgumentRead.Read && isRefused(value)) return ArgumentRead.Invalid(problem)
    return this
}

internal fun <T> allRead(reads: List<ArgumentRead<T>>): ArgumentRead<List<T>> {
    val invalid = reads.filterIsInstance<ArgumentRead.Invalid>().firstOrNull()
    if (invalid != null) return invalid
    return ArgumentRead.Read(reads.filterIsInstance<ArgumentRead.Read<T>>().map { read -> read.value })
}
