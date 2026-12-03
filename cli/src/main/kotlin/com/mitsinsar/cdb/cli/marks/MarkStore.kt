package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.discovery.PortFile

internal sealed interface StoredMarks {
    data class Found(
        val marks: MarkSet,
    ) : StoredMarks

    data object None : StoredMarks

    data class Unreadable(
        val location: String,
        val reason: String,
    ) : StoredMarks
}

internal interface MarkStore {
    fun save(
        app: PortFile,
        marks: MarkSet,
    )

    fun load(app: PortFile): StoredMarks

    fun forget(app: PortFile)
}
