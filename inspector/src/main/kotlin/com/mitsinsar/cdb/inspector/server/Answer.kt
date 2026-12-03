package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import java.net.HttpURLConnection

internal data class Answer(
    val status: Int,
    val contentType: String,
    val body: String,
    val headers: Map<String, String> = emptyMap(),
)

internal fun jsonAnswer(json: JsonObject): Answer =
    Answer(HttpURLConnection.HTTP_OK, JSON_CONTENT_TYPE, json.toJsonText())

internal fun errorAnswer(
    status: Int,
    message: String,
): Answer {
    val body = JsonObject(mapOf("error" to JsonString(message))).toJsonText()
    val headers = if (status == HttpURLConnection.HTTP_BAD_METHOD) mapOf(ALLOW_HEADER to GET_METHOD) else emptyMap()
    return Answer(status, JSON_CONTENT_TYPE, body, headers)
}
