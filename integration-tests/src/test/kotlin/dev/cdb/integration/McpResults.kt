package dev.cdb.integration

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals

const val INITIALIZE_PARAMS =
    """{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"test","version":"1"}}"""

fun succeeded(result: JsonObject): JsonObject {
    assertEquals(JsonBoolean(false), result.fields["isError"], "Result: $result")
    return result
}

fun contentOf(result: JsonObject): List<JsonObject> =
    (result.fields["content"] as JsonArray).items.map { item -> item as JsonObject }

fun textOf(result: JsonObject): String = (contentOf(result).first().fields["text"] as JsonString).value

fun resultOf(answer: JsonObject): JsonObject = answer.fields["result"] as JsonObject

fun toolNamesOf(answer: JsonObject): List<String> {
    val tools = resultOf(answer).fields["tools"] as JsonArray
    return tools.items.map { tool -> ((tool as JsonObject).fields["name"] as JsonString).value }
}
