package dev.cdb.mcp.rpc

import dev.cdb.protocol.json.JsonObject

sealed interface RpcDecodeResult {
    data class Decoded(
        val message: RpcMessage,
    ) : RpcDecodeResult

    data class Rejected(
        val response: JsonObject,
    ) : RpcDecodeResult
}
