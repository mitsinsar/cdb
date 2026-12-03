package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.dump.nodeLine
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.UiNodeCodec

private const val NUMBER_FIELD = "number"
private const val NUMBER_GAP = "  "

internal object MarkListPrinter {
    fun lines(nodes: List<NumberedNode>): List<String> {
        val width = nodes.maxOfOrNull { numbered -> numbered.number.toString().length } ?: 0
        return nodes.map { numbered ->
            numbered.number.toString().padStart(width) + NUMBER_GAP + nodeLine(numbered.node)
        }
    }

    fun json(nodes: List<NumberedNode>): JsonArray = JsonArray(nodes.map(::numberedJson))
}

private fun numberedJson(numbered: NumberedNode): JsonObject {
    val number = NUMBER_FIELD to jsonNumber(numbered.number.toLong())
    return JsonObject(mapOf(number) + UiNodeCodec.encodeFlatObject(numbered.node).fields)
}
