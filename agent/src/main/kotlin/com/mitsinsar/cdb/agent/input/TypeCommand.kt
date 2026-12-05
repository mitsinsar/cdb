package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.MAX_TYPED_UNITS_PER_STEP
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.awt.Component

internal const val MAX_TYPE_UNITS = 10_000
internal const val NO_FOCUS_TO_TYPE_MESSAGE = "No element has keyboard focus; name an element to type into"

internal fun tooLongMessage(text: String): String =
    "The text is ${text.length} UTF-16 units long; at most $MAX_TYPE_UNITS can be typed in one command"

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
        if (type.text.length > MAX_TYPE_UNITS) return Outcome.Failure(AgentError.BadRequest(tooLongMessage(type.text)))
        val focusRequest =
            FocusRequest(
                type.target,
                type.window,
                NO_FOCUS_TO_TYPE_MESSAGE,
                TargetWaitRequest(type.targetWaitMs, client),
                type.scrollIntoView,
            )
        return when (val focus = focusFinder.find(focusRequest)) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> typeInto(focus, type, client)
        }
    }

    private fun typeInto(
        focus: FocusLookup.Found,
        type: Command.Type,
        client: ClientLink,
    ): Outcome =
        when (val sent = keySteps.send(typingSteps(focus.component, type), client)) {
            KeysSent.All -> Outcome.Success(typedResult(type, focus))
            is KeysSent.Stopped -> Outcome.Failure(sent.error)
        }

    private fun typingSteps(
        component: Component,
        type: Command.Type,
    ): List<KeyStep> {
        val clearSteps = if (type.clear) clearingSteps(component) else emptyList()
        val textSteps =
            typingChunks(type.text, MAX_TYPED_UNITS_PER_STEP).map { chunk ->
                pressStep { keySender.typeText(component, chunk) }
            }
        return clearSteps + textSteps
    }

    private fun clearingSteps(component: Component): List<KeyStep> =
        listOf(
            pressStep { keySender.selectAll(component) },
            pressStep { keySender.press(component, KeyPress(KeyName.BACKSPACE)) },
        )

    private fun typedResult(
        type: Command.Type,
        focus: FocusLookup.Found,
    ): CommandResult =
        CommandResult.Typed(focus.node, type.text.codePointCount(0, type.text.length), focus.scrolledSteps)
}
