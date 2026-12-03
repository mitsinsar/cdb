package com.mitsinsar.cdb.protocol

sealed interface DecodeResult<out T> {
    data class Decoded<T>(
        val value: T,
    ) : DecodeResult<T>

    data class Rejected(
        val reason: String,
    ) : DecodeResult<Nothing>
}
