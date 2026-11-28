package dev.cdb.protocol.request

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.decodeObject
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.toJsonText

object RequestCodec {
    fun encode(request: Request): String = request.toJsonObject().toJsonText()

    fun decode(line: String): DecodeResult<Request> = decodeObject(line) { reader -> reader.readRequest() }

    fun decodeEnvelope(line: String): DecodeResult<RequestEnvelope> =
        decodeObject(line) { reader -> reader.readEnvelope() }

    fun decodeCommand(line: String): DecodeResult<Command> = decodeObject(line) { reader -> reader.readCommand() }

    private fun Request.toJsonObject(): JsonObject {
        val envelope =
            jsonObject("id" to id.toJson(), "token" to token.toJson(), "protocolVersion" to protocolVersion.toJson())
        return JsonObject(envelope.fields + command.toJsonObject().fields)
    }

    private fun FieldReader.readRequest(): Request {
        val envelope = readEnvelope()
        return Request(envelope.id, envelope.token, envelope.protocolVersion, readCommand())
    }

    private fun FieldReader.readEnvelope(): RequestEnvelope =
        RequestEnvelope(id = long("id"), token = string("token"), protocolVersion = int("protocolVersion"))
}
