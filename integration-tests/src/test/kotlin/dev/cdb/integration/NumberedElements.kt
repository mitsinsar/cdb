package dev.cdb.integration

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString

fun numberedElementsOf(screenshotJson: JsonObject): List<JsonObject> =
    (screenshotJson.fields["marks"] as JsonArray).items.map { mark -> mark as JsonObject }

fun markNumberOf(
    screenshotJson: JsonObject,
    name: String,
): Int {
    val mark = numberedElementsOf(screenshotJson).firstOrNull { element -> element.fields["name"] == JsonString(name) }
    checkNotNull(mark) { "No numbered element \"$name\" in $screenshotJson" }
    return (mark.fields["number"] as JsonNumber).value.toInt()
}
