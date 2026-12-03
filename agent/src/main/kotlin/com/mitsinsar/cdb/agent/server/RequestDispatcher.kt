package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.request.RequestEnvelope
import com.mitsinsar.cdb.protocol.request.wireName
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal const val UNKNOWN_REQUEST_ID = 0L

internal class RequestDispatcher(
    private val token: String,
    private val handlers: Map<String, CommandHandler>,
) {
    fun dispatch(
        line: String,
        client: ClientLink,
    ): Response =
        when (val envelope = RequestCodec.decodeEnvelope(line)) {
            is DecodeResult.Rejected -> Response(UNKNOWN_REQUEST_ID, badRequest(envelope.reason))
            is DecodeResult.Decoded -> Response(envelope.value.id, answer(envelope.value, line, client))
        }

    private fun answer(
        envelope: RequestEnvelope,
        line: String,
        client: ClientLink,
    ): Outcome {
        if (!hasRightToken(envelope)) return Outcome.Failure(AgentError.Unauthorized)
        if (envelope.protocolVersion != ProtocolVersion.CURRENT) {
            return Outcome.Failure(AgentError.UnsupportedVersion(ProtocolVersion.CURRENT))
        }
        return when (val command = RequestCodec.decodeCommand(line)) {
            is DecodeResult.Rejected -> badRequest(command.reason)
            is DecodeResult.Decoded -> handle(command.value, client)
        }
    }

    private fun hasRightToken(envelope: RequestEnvelope): Boolean {
        val expected = token.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(envelope.token.toByteArray(StandardCharsets.UTF_8), expected)
    }

    private fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val handler = handlers[command.wireName] ?: return badRequest(unsupportedMessage(command))
        return runCatching { handler.handle(command, client) }
            .getOrElse { error -> Outcome.Failure(agentErrorOf(error)) }
    }

    private fun unsupportedMessage(command: Command): String =
        "This agent does not handle ${command::class.simpleName} requests"

    private fun badRequest(reason: String): Outcome = Outcome.Failure(AgentError.BadRequest(reason))
}
