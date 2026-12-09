package com.mitsinsar.cdb.protocol.json

internal sealed class OpenContainer(
    val close: Char,
) {
    abstract fun add(value: JsonValue)

    abstract fun toValue(): JsonValue

    class OpenArray : OpenContainer(']') {
        private val items = mutableListOf<JsonValue>()

        override fun add(value: JsonValue) {
            items.add(value)
        }

        override fun toValue() = JsonArray(items)
    }

    class OpenObject : OpenContainer('}') {
        private val fields = linkedMapOf<String, JsonValue>()
        var pendingKey = ""

        override fun add(value: JsonValue) {
            fields[pendingKey] = value
        }

        override fun toValue() = JsonObject(fields)
    }
}
