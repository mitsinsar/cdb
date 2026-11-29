package dev.cdb.agent.input

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.request.MAX_TYPED_UNITS_PER_STEP
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal const val MAX_TYPE_UNITS = 10_000
internal const val NO_FOCUS_TO_TYPE_MESSAGE = "No element has keyboard focus; name an element to type into"

internal class TypeCommand(
    private val focusFinder: FocusFinder,
    private val keySteps: KeySteps,
    private val keySender: KeySender,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val type = command as Command.Type
        if (type.text.length > MAX_TYPE_UNITS) return Outcome.Failure(AgentError.BadRequest(tooLongMessage(type)))
        return when (val focus = focusFinder.find(FocusRequest(type.target, type.window, NO_FOCUS_TO_TYPE_MESSAGE))) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> typeInto(focus, type, client)
        }
    }

    private fun typeInto(
        focus: FocusLookup.Found,
        type: Command.Type,
        client: ClientLink,
    ): Outcome =
        when (val sent = keySteps.send(focus.component, typingSteps(type), client)) {
            KeysSent.All -> Outcome.Success(typedResult(type, focus))
            is KeysSent.Stopped -> Outcome.Failure(sent.error)
        }

    private fun tooLongMessage(type: Command.Type): String =
        "The text is ${type.text.length} UTF-16 units long; at most $MAX_TYPE_UNITS can be typed in one command"

    private fun typingSteps(type: Command.Type): List<KeyStep> {
        val clearSteps = if (type.clear) clearingSteps() else emptyList()
        val textSteps =
            typingChunks(type.text, MAX_TYPED_UNITS_PER_STEP).map<String, KeyStep> { chunk ->
                { component -> keySender.typeText(component, chunk) }
            }
        return clearSteps + textSteps
    }

    private fun clearingSteps(): List<KeyStep> =
        listOf(
            keySender::selectAll,
            { component -> keySender.press(component, KeyPress(KeyName.BACKSPACE)) },
        )

    private fun typedResult(
        type: Command.Type,
        focus: FocusLookup.Found,
    ): CommandResult = CommandResult.Typed(focus.node, type.text.codePointCount(0, type.text.length))
}
