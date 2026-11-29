package dev.cdb.mcp.rpc

import dev.cdb.protocol.json.JsonObject

sealed interface RpcMessage {
    val method: String
    val params: JsonObject?

    data class Request(
        val id: RpcId,
        override val method: String,
        override val params: JsonObject?,
    ) : RpcMessage

    data class Notification(
        override val method: String,
        override val params: JsonObject?,
    ) : RpcMessage
}
