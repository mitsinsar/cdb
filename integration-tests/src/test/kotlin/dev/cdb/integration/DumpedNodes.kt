@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.tree.UiNode

const val COUNTER_TIMEOUT_MS = 10_000L
const val DROPPED_TIMEOUT_MS = 10_000L

fun dumpNodes(app: SampleAppProcess): List<UiNode> {
    val outcome = (app.client.send(Command.Dump(window = null)) as? ClientResult.Answered)?.outcome
    val tree = (outcome as? Response.Outcome.Success)?.result as? CommandResult.TreeResult
    return tree?.windows.orEmpty().flatMap { window -> flattenNodes(window.root) }
}

fun awaitNamedNode(
    app: SampleAppProcess,
    name: String,
): UiNode {
    val node = awaitValue(STARTUP_TIMEOUT_MS) { dumpNodes(app).firstOrNull { node -> node.name == name } }
    return checkNotNull(node) { "The sample window showed no \"$name\" within $STARTUP_TIMEOUT_MS ms" }
}

fun hasNodeNamedWithin(
    app: SampleAppProcess,
    name: String,
    timeoutMs: Long,
): Boolean = awaitCondition(timeoutMs) { dumpNodes(app).any { node -> node.name == name } }

fun readNamedValue(
    app: SampleAppProcess,
    name: String,
): String? = dumpNodes(app).firstOrNull { node -> node.name == name }?.value
