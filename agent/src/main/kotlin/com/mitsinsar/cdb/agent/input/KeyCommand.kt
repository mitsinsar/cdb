package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.awt.Component

internal const val NO_FOCUS_TO_PRESS_MESSAGE = "No element has keyboard focus; name an element to press the keys on"

internal class KeyCommand(
    private val focusFinder: FocusFinder,
    private val keySteps: KeySteps,
    private val keySender: KeySender,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val key = command as Command.Key
        val focusRequest =
            FocusRequest(key.target, key.window, NO_FOCUS_TO_PRESS_MESSAGE, TargetWaitRequest(key.targetWaitMs, client))
        return when (val focus = focusFinder.find(focusRequest)) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> press(focus, key, client)
        }
    }

    private fun press(
        focus: FocusLookup.Found,
        key: Command.Key,
        client: ClientLink,
    ): Outcome =
        when (val sent = keySteps.send(pressSteps(focus.component, key), client)) {
            KeysSent.All -> Outcome.Success(CommandResult.Pressed(focus.node))
            is KeysSent.Stopped -> Outcome.Failure(sent.error)
        }

    private fun pressSteps(
        component: Component,
        key: Command.Key,
    ): List<KeyStep> =
        key.keys.map<KeyPress, KeyStep> { keyPress ->
            { keySender.press(component, keyPress) }
        }
}
