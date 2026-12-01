package dev.cdb.agent.window

import dev.cdb.agent.edt.EdtRunner
import java.awt.AWTEvent

internal data class WindowCommandSetup(
    val edtRunner: EdtRunner,
    val settle: WindowSettle,
    val clock: WindowWaitClock,
    val post: (AWTEvent) -> Unit,
)
