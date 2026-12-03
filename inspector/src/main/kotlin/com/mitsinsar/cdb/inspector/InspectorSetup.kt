package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.protocol.request.WindowSelector

data class InspectorSetup(
    val source: SnapshotSource,
    val wording: NodeWording,
    val session: InspectorSession,
    val clock: () -> Long,
)

data class InspectorSession(
    val appName: String,
    val initialWindow: WindowSelector?,
)
