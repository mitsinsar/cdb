package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.wireName

fun AgentError.describe(): String =
    when (this) {
        AgentError.Unauthorized -> "The token is missing or wrong"
        is AgentError.UnsupportedVersion -> "Protocol version not supported; the agent speaks version $supported"
        is AgentError.BadRequest -> message
        is AgentError.NotFound -> describeNotFound(this)
        is AgentError.Ambiguous -> describeAmbiguous(this)
        is AgentError.CheckFailed -> "The check failed on the ${node.role} element"
        is AgentError.Timeout -> message
        is AgentError.Internal -> message
        AgentError.Busy -> "The agent holds as many connections as it can and did not read the request"
        is AgentError.HookFailed -> describeHookFailed(this)
    }

private fun describeNotFound(error: AgentError.NotFound): String {
    if (error.subject == MissingSubject.LINK_HANDLER) return "No link handler is registered"
    if (error.subject == MissingSubject.FILE_DIALOG) return "No file dialog open"
    val missing = "No ${subjectName(error.subject)} matches"
    if (error.closest.isEmpty()) return missing
    return "$missing. Closest: ${error.closest.joinToString(", ") { text -> "\"$text\"" }}"
}

private fun subjectName(subject: MissingSubject): String =
    if (subject == MissingSubject.MENU) "menu bar entry" else subject.wireName()

private fun describeHookFailed(error: AgentError.HookFailed): String =
    when (val hook = error.hook) {
        is FailedHook.Route -> "The handler of route ${hook.name} threw ${error.exception}"
        is FailedHook.Link -> "The link handler threw ${error.exception} while opening ${hook.link}"
    }

private fun describeAmbiguous(error: AgentError.Ambiguous): String {
    if (error.windows.isNotEmpty()) return "${error.windows.size} windows match; name one by title or index"
    return "${error.matches.size} elements match; narrow the selector or pass an index"
}
