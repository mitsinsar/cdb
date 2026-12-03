package com.mitsinsar.cdb.protocol.discovery

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.decodeObject
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.toJsonText

private const val CDB_HOME_FIELD = "cdbHome"
private const val NAME_FIELD = "name"
private const val LAUNCH_ID_FIELD = "launchId"

object AgentArgumentsCodec {
    fun encode(arguments: AgentArguments): String =
        jsonObject(
            CDB_HOME_FIELD to arguments.cdbHome?.toJson(),
            NAME_FIELD to arguments.name?.toJson(),
            LAUNCH_ID_FIELD to arguments.launchId?.toJson(),
        ).toJsonText()

    fun decode(text: String?): DecodeResult<AgentArguments> {
        if (text.isNullOrBlank()) return DecodeResult.Decoded(AgentArguments())
        return decodeObject(text) { reader -> reader.readArguments() }
    }

    private fun FieldReader.readArguments(): AgentArguments =
        AgentArguments(
            cdbHome = optionalString(CDB_HOME_FIELD),
            name = optionalString(NAME_FIELD),
            launchId = optionalString(LAUNCH_ID_FIELD),
        )
}
