package dev.cdb.protocol.discovery

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.decodeObject
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.toJsonText

private const val CDB_HOME_FIELD = "cdbHome"
private const val NAME_FIELD = "name"

object AgentArgumentsCodec {
    fun encode(arguments: AgentArguments): String =
        jsonObject(
            CDB_HOME_FIELD to arguments.cdbHome?.toJson(),
            NAME_FIELD to arguments.name?.toJson(),
        ).toJsonText()

    fun decode(text: String?): DecodeResult<AgentArguments> {
        if (text.isNullOrBlank()) return DecodeResult.Decoded(AgentArguments())
        return decodeObject(text) { reader -> reader.readArguments() }
    }

    private fun FieldReader.readArguments(): AgentArguments =
        AgentArguments(
            cdbHome = optionalString(CDB_HOME_FIELD),
            name = optionalString(NAME_FIELD),
        )
}
