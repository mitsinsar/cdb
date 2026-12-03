package com.mitsinsar.cdb.cli.window

internal sealed interface ChangeCheck {
    data object Done : ChangeCheck

    data class NotAsAsked(
        val message: String,
    ) : ChangeCheck
}
