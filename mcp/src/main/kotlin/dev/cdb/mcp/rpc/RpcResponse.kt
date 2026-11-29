package dev.cdb.mcp.rpc

import dev.cdb.mcp.json.jsonObject
import dev.cdb.mcp.json.toJson
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

object RpcResponse {
    private const val VERSION = "2.0"

    fun result(
        id: RpcId,
        result: JsonValue,
    ): JsonObject = jsonObject("jsonrpc" to VERSION.toJson(), "id" to id.toJson(), "result" to result)

    fun error(
        id: RpcId?,
        code: Int,
        message: String,
    ): JsonObject =
        jsonObject(
            "jsonrpc" to VERSION.toJson(),
            "id" to (id?.toJson() ?: JsonNull),
            "error" to jsonObject("code" to JsonNumber(code.toDouble()), "message" to message.toJson()),
        )
}
