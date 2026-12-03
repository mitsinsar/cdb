package com.mitsinsar.cdb.protocol.json

sealed interface JsonValue

data class JsonObject(
    val fields: Map<String, JsonValue>,
) : JsonValue

data class JsonArray(
    val items: List<JsonValue>,
) : JsonValue

data class JsonString(
    val value: String,
) : JsonValue

data class JsonNumber(
    val value: Double,
) : JsonValue

data class JsonBoolean(
    val value: Boolean,
) : JsonValue

data object JsonNull : JsonValue
