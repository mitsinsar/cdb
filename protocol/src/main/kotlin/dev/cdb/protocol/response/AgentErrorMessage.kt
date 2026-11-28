package dev.cdb.protocol.response

internal fun AgentError.describe(): String =
    when (this) {
        AgentError.Unauthorized -> "The token is missing or wrong"
        is AgentError.UnsupportedVersion -> "Protocol version not supported; the agent speaks version $supported"
        is AgentError.BadRequest -> message
        is AgentError.NotFound -> describeNotFound(closest)
        is AgentError.Ambiguous -> "${matches.size} elements match; narrow the selector or pass an index"
        is AgentError.Timeout -> message
        is AgentError.Internal -> message
    }

private fun describeNotFound(closest: List<String>): String {
    if (closest.isEmpty()) return "No element matches"
    return "No element matches. Closest: ${closest.joinToString(", ") { text -> "\"$text\"" }}"
}
