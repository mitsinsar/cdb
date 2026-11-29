package dev.cdb.agent.server

import dev.cdb.agent.internalErrorOf
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.RequestCodec
import dev.cdb.protocol.request.RequestEnvelope
import dev.cdb.protocol.request.wireName
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.Response.Outcome
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal const val UNKNOWN_REQUEST_ID = 0L

internal class RequestDispatcher(
    private val token: String,
    private val handlers: Map<String, CommandHandler>,
) {
    fun dispatch(line: String): Response =
        when (val envelope = RequestCodec.decodeEnvelope(line)) {
            is DecodeResult.Rejected -> Response(UNKNOWN_REQUEST_ID, badRequest(envelope.reason))
            is DecodeResult.Decoded -> Response(envelope.value.id, answer(envelope.value, line))
        }

    private fun answer(
        envelope: RequestEnvelope,
        line: String,
    ): Outcome {
        if (!hasRightToken(envelope)) return Outcome.Failure(AgentError.Unauthorized)
        if (envelope.protocolVersion != ProtocolVersion.CURRENT) {
            return Outcome.Failure(AgentError.UnsupportedVersion(ProtocolVersion.CURRENT))
        }
        return when (val command = RequestCodec.decodeCommand(line)) {
            is DecodeResult.Rejected -> badRequest(command.reason)
            is DecodeResult.Decoded -> handle(command.value)
        }
    }

    private fun hasRightToken(envelope: RequestEnvelope): Boolean {
        val expected = token.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(envelope.token.toByteArray(StandardCharsets.UTF_8), expected)
    }

    private fun handle(command: Command): Outcome {
        val handler = handlers[command.wireName] ?: return badRequest(unsupportedMessage(command))
        return runCatching { handler.handle(command) }
            .getOrElse { error -> Outcome.Failure(internalErrorOf(error)) }
    }

    private fun unsupportedMessage(command: Command): String =
        "This agent does not handle ${command::class.simpleName} requests"

    private fun badRequest(reason: String): Outcome = Outcome.Failure(AgentError.BadRequest(reason))
}
