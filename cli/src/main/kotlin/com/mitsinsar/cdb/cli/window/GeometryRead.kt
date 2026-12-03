package com.mitsinsar.cdb.cli.window

internal sealed interface GeometryRead<out T> {
    data class Read<T>(
        val value: T,
    ) : GeometryRead<T>

    data class Refused(
        val message: String,
    ) : GeometryRead<Nothing>
}
