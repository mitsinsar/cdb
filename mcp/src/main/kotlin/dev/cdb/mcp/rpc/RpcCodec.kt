package dev.cdb.mcp.rpc

import dev.cdb.mcp.rpc.RpcDecodeResult.Decoded
import dev.cdb.mcp.rpc.RpcDecodeResult.Rejected
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.parseJson

object RpcCodec {
    fun decode(line: String): RpcDecodeResult =
        when (val parsed = parseJson(line)) {
            is JsonParseResult.Invalid -> rejected(null, RpcErrorCode.PARSE_ERROR, "Invalid JSON: ${parsed.reason}")
            is JsonParseResult.Parsed -> decodeValue(parsed.value)
        }

    private fun decodeValue(value: JsonValue): RpcDecodeResult {
        if (value !is JsonObject) {
            return rejected(
                null,
                RpcErrorCode.INVALID_REQUEST,
                "A request must be a JSON object; batches are not supported",
            )
        }
        val method = (value.fields["method"] as? JsonString)?.value
        if (method == null) return rejected(null, RpcErrorCode.INVALID_REQUEST, "A request needs a string \"method\"")
        val params =
            readParams(value)
                ?: return rejected(readIdOrNull(value), RpcErrorCode.INVALID_REQUEST, "\"params\" must be an object")
        return decodeWithId(value, method, params.value)
    }

    private fun decodeWithId(
        value: JsonObject,
        method: String,
        params: JsonObject?,
    ): RpcDecodeResult {
        val rawId = value.fields["id"] ?: return Decoded(RpcMessage.Notification(method, params))
        val id =
            toRpcId(rawId)
                ?: return rejected(null, RpcErrorCode.INVALID_REQUEST, "\"id\" must be an integer or a string")
        return Decoded(RpcMessage.Request(id, method, params))
    }

    private fun readParams(value: JsonObject): Params? =
        when (val raw = value.fields["params"]) {
            null, JsonNull -> Params(null)
            is JsonObject -> Params(raw)
            else -> null
        }

    private fun readIdOrNull(value: JsonObject): RpcId? = value.fields["id"]?.let(::toRpcId)

    private fun toRpcId(raw: JsonValue): RpcId? =
        when {
            raw is JsonString -> RpcId.StringId(raw.value)
            raw is JsonNumber && raw.value == Math.rint(raw.value) -> RpcId.NumberId(raw.value.toLong())
            else -> null
        }

    private fun rejected(
        id: RpcId?,
        code: Int,
        message: String,
    ): RpcDecodeResult = Rejected(RpcResponse.error(id, code, message))

    private data class Params(
        val value: JsonObject?,
    )
}
