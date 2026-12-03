package com.mitsinsar.cdb.protocol.request

sealed interface WindowChange {
    data object Focus : WindowChange

    data class Move(
        val x: Int,
        val y: Int,
    ) : WindowChange

    data class Resize(
        val width: Int,
        val height: Int,
    ) : WindowChange

    data object Minimise : WindowChange

    data object Restore : WindowChange

    data class Close(
        val timeoutMs: Long,
    ) : WindowChange
}
