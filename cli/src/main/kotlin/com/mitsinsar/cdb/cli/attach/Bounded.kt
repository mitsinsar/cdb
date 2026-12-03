package com.mitsinsar.cdb.cli.attach

internal sealed interface Bounded<out T> {
    data class Finished<T>(
        val value: T,
    ) : Bounded<T>

    data object TimedOut : Bounded<Nothing>
}
