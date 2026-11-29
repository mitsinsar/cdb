package dev.cdb.agent.input

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal const val MAX_KEYS_PER_STEP = 32
internal const val NO_FOCUS_TO_TYPE_MESSAGE = "No element has keyboard focus; pass --into"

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
        return when (val focus = focusFinder.find(FocusRequest(type.target, type.window, NO_FOCUS_TO_TYPE_MESSAGE))) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> keySteps.run(focus.component, typingSteps(type), typedResult(type, focus))
        }
    }

    private fun typingSteps(type: Command.Type): List<KeyStep> {
        val clearSteps = if (type.clear) clearingSteps() else emptyList()
        val textSteps =
            type.text.chunked(MAX_KEYS_PER_STEP).map<String, KeyStep> { chunk ->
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
