package com.mitsinsar.cdb.mcp.rpc

import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.protocol.json.JsonValue

sealed interface RpcId {
    data class NumberId(
        val value: Long,
    ) : RpcId

    data class StringId(
        val value: String,
    ) : RpcId
}

fun RpcId.toJson(): JsonValue =
    when (this) {
        is RpcId.NumberId -> value.toJson()
        is RpcId.StringId -> value.toJson()
    }
