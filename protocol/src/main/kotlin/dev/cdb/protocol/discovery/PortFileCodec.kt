package dev.cdb.protocol.discovery

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.decodeObject
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.optionalBoolean
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.toJsonText

private const val ATTACHED_FIELD = "attached"
private const val PORT_FIELD = "port"
private const val LOWEST_PORT = 1
private const val HIGHEST_PORT = 65_535

object PortFileCodec {
    fun encode(portFile: PortFile): String =
        jsonObject(
            "pid" to portFile.pid.toJson(),
            PORT_FIELD to portFile.port.toJson(),
            "token" to portFile.token.toJson(),
            "name" to portFile.name.toJson(),
            "agentVersion" to portFile.agentVersion.toJson(),
            "protocolVersion" to portFile.protocolVersion.toJson(),
            "startedAt" to portFile.startedAt.toJson(),
            "launchId" to portFile.launchId?.toJson(),
            ATTACHED_FIELD to portFile.isAttached.takeIf { isAttached -> isAttached }?.toJson(),
        ).toJsonText()

    fun decode(text: String): DecodeResult<PortFile> = decodeObject(text) { reader -> reader.readPortFile() }

    private fun FieldReader.readPortFile(): PortFile =
        PortFile(
            pid = long("pid"),
            port = readPort(),
            token = string("token"),
            name = string("name"),
            agentVersion = string("agentVersion"),
            protocolVersion = int("protocolVersion"),
            startedAt = string("startedAt"),
            launchId = optionalString("launchId"),
            isAttached = optionalBoolean(ATTACHED_FIELD) ?: false,
        )

    private fun FieldReader.readPort(): Int {
        val port = int(PORT_FIELD)
        if (port !in LOWEST_PORT..HIGHEST_PORT) reject(PORT_FIELD, "must be between $LOWEST_PORT and $HIGHEST_PORT")
        return port
    }
}
