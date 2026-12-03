package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.json.parseJson

internal fun runJson(
    fileName: String,
    result: RunResult,
): JsonObject =
    jsonObjectOf(
        "file" to JsonString(fileName),
        "stepCount" to jsonNumber(result.stepCount.toLong()),
        "exitCode" to jsonNumber(result.exitCode.toLong()),
        "durationMs" to jsonNumber(result.durationMs),
        "steps" to JsonArray(result.ran.map(::stepJson)),
    )

private fun stepJson(ran: RanStep): JsonObject =
    jsonObjectOf(
        "line" to jsonNumber(ran.step.line.toLong()),
        "step" to JsonString(ran.step.label),
        "exitCode" to jsonNumber(ran.outcome.exitCode.toLong()),
        "durationMs" to jsonNumber(ran.outcome.durationMs),
        "output" to JsonArray(ran.outcome.stdoutLines.map(::outputLineJson)),
        "stderr" to JsonArray(ran.outcome.stderrLines.map(::JsonString)),
    )

private fun outputLineJson(line: String): JsonValue =
    when (val parsed = parseJson(line)) {
        is JsonParseResult.Parsed -> parsed.value
        is JsonParseResult.Invalid -> JsonString(line)
    }
