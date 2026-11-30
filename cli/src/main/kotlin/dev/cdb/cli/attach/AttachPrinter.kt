package dev.cdb.cli.attach

import dev.cdb.cli.CliText
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString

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
