package com.mitsinsar.cdb.agent.hooks

import java.util.function.Consumer
import java.util.function.Supplier

internal data class BridgeAnswers(
    val states: Any?,
    val routes: Any?,
    val links: Any?,
)

internal fun bridgeProblemOf(answers: BridgeAnswers): String? =
    mapProblemOf(answers.states, HookBridgeNames.STATES_METHOD, Supplier::class.java)
        ?: mapProblemOf(answers.routes, HookBridgeNames.ROUTES_METHOD, Consumer::class.java)
        ?: linksProblemOf(answers.links)

private fun mapProblemOf(
    answer: Any?,
    method: String,
    valueType: Class<*>,
): String? {
    val entries = answer as? Map<*, *> ?: return "AgentBridge.$method() did not answer a map"
    if (entries.keys.any { name -> name !is String }) return "AgentBridge.$method() holds a name that is not a String"
    if (entries.values.all(valueType::isInstance)) return null
    return "AgentBridge.$method() holds a value that is not a ${valueType.simpleName}"
}

private fun linksProblemOf(answer: Any?): String? {
    if (answer == null || answer is Consumer<*>) return null
    return "AgentBridge.${HookBridgeNames.LINKS_METHOD}() did not answer a Consumer"
}
