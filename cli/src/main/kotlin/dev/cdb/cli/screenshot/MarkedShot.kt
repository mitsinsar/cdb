package dev.cdb.cli.screenshot

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.marks.MarkChoice

internal data class NumberedWindow(
    val index: Int,
    val choice: MarkChoice,
)

internal sealed interface MarkedShot {
    class Drawn(
        val png: ByteArray,
        val numbered: NumberedWindow,
        val notes: List<String>,
    ) : MarkedShot

    data class Failed(
        val failure: CommandFailure,
    ) : MarkedShot
}
