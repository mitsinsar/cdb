package dev.cdb.cli.marks

import dev.cdb.cli.dump.nodeLine
import dev.cdb.cli.output.jsonNumber
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

private const val NUMBER_FIELD = "number"
private const val FOUND_NODES_FIELD = "nodes"
private const val NUMBER_GAP = "  "

internal object MarkListPrinter {
    fun lines(nodes: List<NumberedNode>): List<String> {
        val width = nodes.maxOfOrNull { numbered -> numbered.number.toString().length } ?: 0
        return nodes.map { numbered ->
            numbered.number.toString().padStart(width) + NUMBER_GAP + nodeLine(numbered.node)
        }
    }

    fun json(nodes: List<NumberedNode>): JsonArray =
        JsonArray(
            nodes.zip(flatNodeObjectsOf(nodes)) { numbered, node ->
                JsonObject(mapOf(NUMBER_FIELD to jsonNumber(numbered.number.toLong())) + node.fields)
            },
        )
}

private fun flatNodeObjectsOf(nodes: List<NumberedNode>): List<JsonObject> {
    val found = CommandResultCodec.encodeObject(CommandResult.Matches(nodes.map { numbered -> numbered.node }))
    val items = (found.fields[FOUND_NODES_FIELD] as? JsonArray)?.items.orEmpty()
    return items.filterIsInstance<JsonObject>()
}
