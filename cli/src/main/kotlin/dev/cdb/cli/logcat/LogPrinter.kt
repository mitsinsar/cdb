package dev.cdb.cli.logcat

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.response.LogLevel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

internal object LogPrinter {
    fun text(
        line: LogLine,
        zone: ZoneId,
    ): String {
        if (line.isContinuation) return line.message
        val head = listOfNotNull(timeText(line.time, zone), letterOf(line.level), messageText(line)).joinToString(" ")
        val stackTrace = line.stackTrace ?: return head
        return "$head\n$stackTrace"
    }

    fun json(line: LogLine): JsonObject =
        jsonObjectOf(
            "seq" to jsonNumber(line.seq),
            "time" to nullableJson(line.time?.toString()),
            "level" to JsonString(line.level.wireName()),
            "source" to JsonString(line.source.wireName()),
            "thread" to nullableJson(line.thread),
            "logger" to nullableJson(line.logger),
            "message" to JsonString(line.message),
            "stackTrace" to nullableJson(line.stackTrace),
            "uncaught" to JsonBoolean(line.isUncaught),
        )
}

private fun timeText(
    time: Instant?,
    zone: ZoneId,
): String? = time?.atZone(zone)?.format(TIME_FORMAT)

private fun letterOf(level: LogLevel): String =
    when (level) {
        LogLevel.TRACE -> "T"
        LogLevel.DEBUG -> "D"
        LogLevel.INFO -> "I"
        LogLevel.WARN -> "W"
        LogLevel.ERROR -> "E"
        LogLevel.UNKNOWN -> "?"
    }

private fun messageText(line: LogLine): String {
    val logger = line.logger ?: return line.message
    return "$logger: ${line.message}"
}

private fun nullableJson(text: String?): JsonValue {
    if (text == null) return JsonNull
    return JsonString(text)
}
