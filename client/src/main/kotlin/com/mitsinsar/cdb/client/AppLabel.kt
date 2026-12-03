package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.discovery.PortFile

internal fun labelOf(app: PortFile): String = ClientText.appLabel(app.name, app.pid)
