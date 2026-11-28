package dev.cdb.agent.server

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.Request
import dev.cdb.protocol.request.RequestCodec
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.Response.Outcome
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import kotlin.reflect.KClass

internal const val UNKNOWN_REQUEST_ID = 0L

class RequestDispatcher(
    private val token: String,
    private val handlers: Map<KClass<out Command>, CommandHandler>,
) {
    fun dispatch(line: String): Response =
        when (val decoded = RequestCodec.decode(line)) {
            is DecodeResult.Rejected -> Response(UNKNOWN_REQUEST_ID, badRequest(decoded.reason))
            is DecodeResult.Decoded -> Response(decoded.value.id, answer(decoded.value))
        }

    private fun answer(request: Request): Outcome {
        if (!hasRightToken(request)) return Outcome.Failure(AgentError.Unauthorized)
        if (request.protocolVersion != ProtocolVersion.CURRENT) {
            return Outcome.Failure(AgentError.UnsupportedVersion(ProtocolVersion.CURRENT))
        }
        val handler = handlers[request.command::class] ?: return unsupported(request.command)
        return runHandler(handler, request.command)
    }

    private fun hasRightToken(request: Request): Boolean {
        val expected = token.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(request.token.toByteArray(StandardCharsets.UTF_8), expected)
    }

    private fun unsupported(command: Command): Outcome =
        badRequest("This agent does not handle ${command::class.simpleName} requests")

    private fun badRequest(reason: String): Outcome = Outcome.Failure(AgentError.BadRequest(reason))

    private fun runHandler(
        handler: CommandHandler,
        command: Command,
    ): Outcome =
        runCatching { handler.handle(command) }
            .getOrElse { error -> Outcome.Failure(AgentError.Internal(error.message ?: error.toString())) }
}
