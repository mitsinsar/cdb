package dev.cdb.agent.window

import dev.cdb.agent.edt.EdtRunner
import java.awt.AWTEvent

internal data class WindowCommandSetup(
    val edtRunner: EdtRunner,
    val post: (AWTEvent) -> Unit,
)
