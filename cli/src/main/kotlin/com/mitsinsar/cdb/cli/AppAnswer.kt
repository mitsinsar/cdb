package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.CommandResult

internal data class AppAnswer<T : CommandResult>(
    val app: PortFile,
    val result: T,
    val note: String? = null,
)
