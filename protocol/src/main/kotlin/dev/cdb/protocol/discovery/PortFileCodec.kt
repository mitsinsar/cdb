package dev.cdb.protocol.discovery

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.decodeObject
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.toJsonText

object PortFileCodec {
    fun encode(portFile: PortFile): String =
        jsonObject(
            "pid" to portFile.pid.toJson(),
            "port" to portFile.port.toJson(),
            "token" to portFile.token.toJson(),
            "name" to portFile.name.toJson(),
            "agentVersion" to portFile.agentVersion.toJson(),
            "protocolVersion" to portFile.protocolVersion.toJson(),
            "startedAt" to portFile.startedAt.toJson(),
        ).toJsonText()

    fun decode(text: String): DecodeResult<PortFile> = decodeObject(text) { reader -> reader.readPortFile() }

    private fun FieldReader.readPortFile(): PortFile =
        PortFile(
            pid = long("pid"),
            port = int("port"),
            token = string("token"),
            name = string("name"),
            agentVersion = string("agentVersion"),
            protocolVersion = int("protocolVersion"),
            startedAt = string("startedAt"),
        )
}
