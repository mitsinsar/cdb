package dev.cdb.cli.inspect

import dev.cdb.cli.CommandRunner
import dev.cdb.inspector.InspectorSetup
import dev.cdb.inspector.InspectorStart

internal data class InspectSetup(
    val runner: CommandRunner,
    val start: (InspectorSetup) -> InspectorStart,
    val openBrowser: (String) -> BrowserOpen,
    val awaitStop: () -> Unit,
)
