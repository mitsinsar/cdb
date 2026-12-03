package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.json.JsonFieldReader
import com.mitsinsar.cdb.cli.json.optionalString
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.request.FIRST_MARK_NUMBER
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.tree.Bounds

internal fun decodeMarkFile(value: JsonValue): DecodeResult<StoredMarkFile> {
    if (value !is JsonObject) return DecodeResult.Rejected("it is not a JSON object")
    val reader = JsonFieldReader(value)
    val version = reader.long("version")
    reader.problem?.let { problem -> return DecodeResult.Rejected(problem) }
    if (version != MARK_FILE_VERSION) {
        return DecodeResult.Rejected("its version is $version, and this cdb reads version $MARK_FILE_VERSION")
    }
    val stored = reader.readMarkFile()
    reader.problem?.let { problem -> return DecodeResult.Rejected(problem) }
    return DecodeResult.Decoded(stored)
}

private fun JsonFieldReader.readMarkFile(): StoredMarkFile {
    val pid = long("pid")
    val startedAt = string("startedAt")
    val window = int("window")
    val marks = children("marks").map { mark -> mark.readMark() }
    rejectRepeatedNumber(marks)
    return StoredMarkFile(pid, startedAt, MarkSet(window, marks))
}

private fun JsonFieldReader.readMark(): Mark {
    val number = int("number")
    if (number < FIRST_MARK_NUMBER) reject("number", "$FIRST_MARK_NUMBER or more")
    return Mark(number, child("element").readElement())
}

private fun JsonFieldReader.rejectRepeatedNumber(marks: List<Mark>) {
    val counts = marks.groupingBy { mark -> mark.number }.eachCount()
    val repeated = counts.filterValues { count -> count > 1 }.keys.firstOrNull() ?: return
    reject("number", "unique, but $repeated appears more than once")
}

private fun JsonFieldReader.readElement(): MarkedElement =
    MarkedElement(
        role = nonBlankString("role"),
        name = optionalString("name"),
        testTag = optionalString("testTag"),
        windowIndex = int("windowIndex"),
        bounds = child("bounds").readBounds(),
    )

private fun JsonFieldReader.int(name: String): Int {
    val value = long(name)
    if (value !in Int.MIN_VALUE..Int.MAX_VALUE) reject(name, "an integer from ${Int.MIN_VALUE} to ${Int.MAX_VALUE}")
    return value.toInt()
}

private fun JsonFieldReader.nonBlankString(name: String): String {
    val text = string(name)
    if (text.isBlank()) reject(name, "a non-blank string")
    return text
}

private fun JsonFieldReader.readBounds(): Bounds = Bounds(double("x"), double("y"), size("width"), size("height"))

private fun JsonFieldReader.size(name: String): Double {
    val value = double(name)
    if (value < 0) reject(name, "0 or more")
    return value
}
