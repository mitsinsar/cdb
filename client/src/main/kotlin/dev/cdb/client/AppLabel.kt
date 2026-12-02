package dev.cdb.client

import dev.cdb.protocol.discovery.PortFile

internal fun labelOf(app: PortFile): String = ClientText.appLabel(app.name, app.pid)
