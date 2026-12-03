package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonNumberOrNull
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.output.jsonTextOrNull
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.process.ComposeVersions
import com.mitsinsar.cdb.protocol.process.MemoryFacts
import com.mitsinsar.cdb.protocol.process.MemoryUse
import com.mitsinsar.cdb.protocol.process.RuntimeFacts
import com.mitsinsar.cdb.protocol.process.ThreadCounts

private const val THREAD_DUMP_FIELD = "threadDump"

internal object InfoJson {
    fun json(view: ProcessView): JsonObject {
        val dumpFields = view.threads?.let { threads -> listOf(threadDumpField(threads)) }.orEmpty()
        return JsonObject((summaryFields(view) + dumpFields).toMap())
    }
}

private fun threadDumpField(threads: List<ThreadLine>): Pair<String, JsonValue> =
    THREAD_DUMP_FIELD to JsonArray(threads.map(::threadJson))

private fun summaryFields(view: ProcessView): List<Pair<String, JsonValue>> =
    listOf(
        "name" to JsonString(view.app.name),
        "pid" to jsonNumber(view.app.pid),
        "agentVersion" to JsonString(view.app.agentVersion),
        "uptimeMs" to jsonNumber(view.report.runtime.uptimeMs),
        "startedAt" to JsonString(view.startedAt),
        "java" to javaJson(view.report.runtime),
        "system" to systemJson(view.report.runtime),
        "compose" to composeJson(view.report.compose),
        "memory" to memoryJson(view.report.memory),
        "threads" to threadCountsJson(view.report.threads),
        "cpu" to cpuJson(view),
    )

private fun javaJson(runtime: RuntimeFacts): JsonObject =
    jsonObjectOf(
        "version" to jsonTextOrNull(runtime.javaVersion),
        "vendor" to jsonTextOrNull(runtime.javaVendor),
        "vmName" to jsonTextOrNull(runtime.vmName),
        "vmVersion" to jsonTextOrNull(runtime.vmVersion),
        "vmVendor" to jsonTextOrNull(runtime.vmVendor),
    )

private fun systemJson(runtime: RuntimeFacts): JsonObject =
    jsonObjectOf(
        "name" to jsonTextOrNull(runtime.osName),
        "version" to jsonTextOrNull(runtime.osVersion),
        "arch" to jsonTextOrNull(runtime.osArch),
        "processors" to jsonNumber(runtime.processors.toLong()),
    )

private fun composeJson(versions: ComposeVersions): JsonObject =
    jsonObjectOf("version" to jsonTextOrNull(versions.compose), "skikoVersion" to jsonTextOrNull(versions.skiko))

private fun memoryJson(memory: MemoryFacts): JsonObject =
    jsonObjectOf("heap" to memoryUseJson(memory.heap), "nonHeap" to memoryUseJson(memory.nonHeap))

private fun memoryUseJson(use: MemoryUse): JsonObject =
    jsonObjectOf(
        "usedBytes" to jsonNumber(use.usedBytes),
        "committedBytes" to jsonNumber(use.committedBytes),
        "maxBytes" to jsonNumberOrNull(use.maxBytes),
    )

private fun threadCountsJson(counts: ThreadCounts): JsonObject =
    jsonObjectOf(
        "live" to jsonNumber(counts.live.toLong()),
        "daemon" to jsonNumber(counts.daemon.toLong()),
        "peak" to jsonNumber(counts.peak.toLong()),
    )

private fun cpuJson(view: ProcessView): JsonObject =
    jsonObjectOf(
        "recentPercent" to (view.recentPercent?.let(::JsonNumber) ?: JsonNull),
        "sampleMs" to jsonNumber(view.sampleMs),
        "totalMs" to jsonNumberOrNull(view.report.cpu.totalMs),
    )

private fun threadJson(line: ThreadLine): JsonObject =
    jsonObjectOf(
        "id" to jsonNumber(line.snapshot.id),
        "name" to JsonString(line.snapshot.name),
        "state" to JsonString(line.snapshot.state.wireName()),
        "isDaemon" to JsonBoolean(line.snapshot.isDaemon),
        "isEventThread" to JsonBoolean(line.isEventThread),
        "lock" to jsonTextOrNull(line.snapshot.lock),
        "lockOwner" to jsonTextOrNull(line.snapshot.lockOwner),
        "frames" to JsonArray(line.snapshot.frames.map(::JsonString)),
        "isStackCut" to JsonBoolean(line.snapshot.isStackCut),
    )
