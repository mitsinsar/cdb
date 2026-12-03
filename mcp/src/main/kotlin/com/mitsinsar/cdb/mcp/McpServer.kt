package com.mitsinsar.cdb.mcp

import com.mitsinsar.cdb.mcp.rpc.RpcCodec
import com.mitsinsar.cdb.mcp.rpc.RpcDecodeResult
import com.mitsinsar.cdb.mcp.rpc.RpcErrorCode
import com.mitsinsar.cdb.mcp.rpc.RpcMessage
import com.mitsinsar.cdb.mcp.rpc.RpcResponse
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.json.toJsonText
import java.io.BufferedReader
import java.io.PrintStream
import java.io.Writer

class McpStreams(
    val input: BufferedReader,
    val output: Writer,
    val diagnostics: PrintStream,
)

class McpServer(
    private val session: McpSession,
    private val streams: McpStreams,
) {
    fun run() {
        streams.input
            .lineSequence()
            .filter { line -> line.isNotBlank() }
            .forEach { line -> respondTo(line) }
    }

    private fun respondTo(line: String) {
        when (val decoded = RpcCodec.decode(line)) {
            is RpcDecodeResult.Rejected -> write(decoded.response)
            is RpcDecodeResult.Decoded -> handleSafely(decoded.message)?.let { response -> write(response) }
        }
    }

    private fun handleSafely(message: RpcMessage): JsonValue? =
        runCatching { session.handle(message) }.getOrElse { error ->
            streams.diagnostics.print(error.stackTraceToString())
            internalError(message, error)
        }

    private fun internalError(
        message: RpcMessage,
        error: Throwable,
    ): JsonValue? {
        if (message !is RpcMessage.Request) return null
        return RpcResponse.error(message.id, RpcErrorCode.INTERNAL_ERROR, "Internal error: ${error::class.simpleName}")
    }

    private fun write(response: JsonValue) {
        streams.output.write(response.toJsonText())
        streams.output.write("\n")
        streams.output.flush()
    }
}
