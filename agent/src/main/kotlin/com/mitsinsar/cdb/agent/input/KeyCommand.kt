package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.awt.Component

internal const val NO_FOCUS_TO_PRESS_MESSAGE = "No element has keyboard focus; name an element to press the keys on"

internal class KeyCommand(
    private val focusFinder: FocusFinder,
    private val keySteps: KeySteps,
    private val keyInput: KeyInput,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val key = command as Command.Key
        if (key.target != null) return pressOnTarget(key, client)
        return pressWithoutTarget(key, client)
    }

    private fun pressOnTarget(
        key: Command.Key,
        client: ClientLink,
    ): Outcome =
        when (val focus = focusFinder.find(focusRequest(key, client))) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> routeThenPress(key, focus, client)
        }

    private fun routeThenPress(
        key: Command.Key,
        focus: FocusLookup.Found,
        client: ClientLink,
    ): Outcome =
        when (val routing = keyInput.shortcutRouter.route(key.keys, key.window)) {
            is KeyRouting.Refused -> Outcome.Failure(routing.error)
            is KeyRouting.Routed -> press(PressPlan(routing.routes, focus.component, focus.node), client)
        }

    private fun pressWithoutTarget(
        key: Command.Key,
        client: ClientLink,
    ): Outcome =
        when (val routing = keyInput.shortcutRouter.route(key.keys, key.window)) {
            is KeyRouting.Refused -> Outcome.Failure(routing.error)
            is KeyRouting.Routed -> pressRouted(key, routing.routes, client)
        }

    private fun pressRouted(
        key: Command.Key,
        routes: List<KeyRoute>,
        client: ClientLink,
    ): Outcome {
        val menuRoutes = routes.filterIsInstance<KeyRoute.ToMenuItem>()
        if (menuRoutes.size == routes.size) return pressMenuItems(menuRoutes, client)
        return when (val focus = focusFinder.find(focusRequest(key, client))) {
            is FocusLookup.Refused -> Outcome.Failure(focus.error)
            is FocusLookup.Found -> press(PressPlan(routes, focus.component, focus.node), client)
        }
    }

    private fun pressMenuItems(
        menuRoutes: List<KeyRoute.ToMenuItem>,
        client: ClientLink,
    ): Outcome = answerFor(keySteps.send(menuRoutes.map(::menuItemStep), client), node = null, menuRoutes)

    private fun press(
        plan: PressPlan,
        client: ClientLink,
    ): Outcome {
        val steps = plan.routes.map { route -> stepFor(route, plan.component) }
        return answerFor(keySteps.send(steps, client), plan.node, plan.routes)
    }

    private fun stepFor(
        route: KeyRoute,
        component: Component,
    ): KeyStep =
        when (route) {
            is KeyRoute.ToMenuItem -> menuItemStep(route)
            is KeyRoute.ToFocusedElement -> pressStep { keyInput.keySender.press(component, route.keyPress) }
        }

    private fun menuItemStep(route: KeyRoute.ToMenuItem): KeyStep = { run -> chooseMenuItem(route, run) }

    private fun focusRequest(
        key: Command.Key,
        client: ClientLink,
    ): FocusRequest =
        FocusRequest(key.target, key.window, NO_FOCUS_TO_PRESS_MESSAGE, TargetWaitRequest(key.targetWaitMs, client))

    private data class PressPlan(
        val routes: List<KeyRoute>,
        val component: Component,
        val node: UiNode?,
    )
}

// The item is checked again in the click's own step: an earlier key may have disabled it since routing. A step that
// runs after its UI-thread timeout has already been answered as timed out, so it must click nothing.
private fun chooseMenuItem(
    route: KeyRoute.ToMenuItem,
    run: EdtRun,
): KeyStepResult {
    if (!route.isEnabled()) return KeyStepResult.Refused(route.disabledRefusal)
    if (run.tryCommit()) route.click()
    return KeyStepResult.Sent
}

private fun answerFor(
    sent: KeysSent,
    node: UiNode?,
    routes: List<KeyRoute>,
): Outcome =
    when (sent) {
        KeysSent.All -> Outcome.Success(CommandResult.Pressed(node, menuPathsOf(routes)))
        is KeysSent.Stopped -> Outcome.Failure(sent.error)
    }

private fun menuPathsOf(routes: List<KeyRoute>): List<List<String>> =
    routes.filterIsInstance<KeyRoute.ToMenuItem>().map { route -> route.path }
