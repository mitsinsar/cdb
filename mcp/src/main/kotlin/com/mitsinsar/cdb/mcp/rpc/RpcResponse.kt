package com.mitsinsar.cdb.mcp.rpc

import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue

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
