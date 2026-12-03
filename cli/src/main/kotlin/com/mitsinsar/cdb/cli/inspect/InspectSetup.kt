package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.inspector.InspectorSetup
import com.mitsinsar.cdb.inspector.InspectorStart

internal data class InspectSetup(
    val runner: CommandRunner,
    val start: (InspectorSetup) -> InspectorStart,
    val openBrowser: (String) -> BrowserOpen,
    val awaitStop: () -> Unit,
)
