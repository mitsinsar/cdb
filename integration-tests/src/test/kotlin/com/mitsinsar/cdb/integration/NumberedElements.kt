package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import java.nio.file.Path

fun numberedElementsOf(screenshotJson: JsonObject): List<JsonObject> =
    (screenshotJson.fields["marks"] as JsonArray).items.map { mark -> mark as JsonObject }

fun markNumberOf(
    screenshotJson: JsonObject,
    name: String,
): Int = markNumberWith(screenshotJson, "name", name)

fun markNumberTagged(
    screenshotJson: JsonObject,
    tag: String,
): Int = markNumberWith(screenshotJson, "testTag", tag)

fun numberedScreenshot(
    cdbHome: Path,
    output: Path,
): JsonObject {
    val result = runCli(cdbHome, listOf("screenshot", "--marks", "--json", "-o", output.toString()))
    check(result.statusCode == 0) { "screenshot --marks failed: ${result.stderr}" }
    return parseObject(result.stdout.trim())
}

private fun markNumberWith(
    screenshotJson: JsonObject,
    field: String,
    value: String,
): Int {
    val mark = numberedElementsOf(screenshotJson).firstOrNull { element -> element.fields[field] == JsonString(value) }
    checkNotNull(mark) { "No numbered element with $field \"$value\" in $screenshotJson" }
    return (mark.fields["number"] as JsonNumber).value.toInt()
}
