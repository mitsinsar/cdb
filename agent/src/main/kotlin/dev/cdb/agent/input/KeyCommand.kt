package dev.cdb.agent.input

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal const val NO_FOCUS_TO_PRESS_MESSAGE = "No element has keyboard focus; pass --on"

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
        return when (val focus = focusFinder.find(FocusRequest(key.target, key.window, NO_FOCUS_TO_PRESS_MESSAGE))) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> keySteps.run(focus.component, pressSteps(key), CommandResult.Pressed(focus.node))
        }
    }

    private fun pressSteps(key: Command.Key): List<KeyStep> =
        key.keys.map<KeyPress, KeyStep> { keyPress ->
            { component -> keySender.press(component, keyPress) }
        }
}
