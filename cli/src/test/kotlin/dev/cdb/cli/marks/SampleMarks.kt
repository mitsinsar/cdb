package dev.cdb.cli.marks

import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.tree.Bounds

internal fun sampleMarkSet(name: String? = "Save"): MarkSet =
    MarkSet(
        window = 0,
        marks =
            listOf(
                Mark(1, MarkedElement("push button", name, "save", 0, Bounds(0.0, 295.0, 101.0, 36.0))),
                Mark(2, MarkedElement("text", null, null, 0, Bounds(0.0, 65.0, 280.5, 56.0))),
            ),
    )
