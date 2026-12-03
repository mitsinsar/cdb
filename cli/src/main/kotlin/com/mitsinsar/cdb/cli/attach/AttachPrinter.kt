package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

internal object AttachPrinter {
    fun text(result: AttachResult.Attached): String = AttachText.attached(labelOf(result.portFile))

    fun text(result: AttachResult.AlreadyAttached): String = AttachText.alreadyAttached(labelOf(result.portFile))

    fun json(
        portFile: PortFile,
        isAlreadyAttached: Boolean,
    ): JsonObject =
        jsonObjectOf(
            "name" to JsonString(portFile.name),
            "pid" to jsonNumber(portFile.pid),
            "agentVersion" to JsonString(portFile.agentVersion),
            "alreadyAttached" to JsonBoolean(isAlreadyAttached),
        )
}

private fun labelOf(portFile: PortFile): String = CliText.appLabel(portFile.name, portFile.pid)
