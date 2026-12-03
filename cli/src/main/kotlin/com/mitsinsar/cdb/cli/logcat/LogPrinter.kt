package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.output.jsonTextOrNull
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.response.LogLevel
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
            "time" to jsonTextOrNull(line.time?.toString()),
            "level" to JsonString(line.level.wireName()),
            "source" to JsonString(line.source.wireName()),
            "thread" to jsonTextOrNull(line.thread),
            "logger" to jsonTextOrNull(line.logger),
            "message" to JsonString(line.message),
            "stackTrace" to jsonTextOrNull(line.stackTrace),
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
