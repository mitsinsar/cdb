package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.childrenOrNull
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.process.readComposeVersions
import dev.cdb.protocol.process.readCpuSample
import dev.cdb.protocol.process.readMemoryFacts
import dev.cdb.protocol.process.readRuntimeFacts
import dev.cdb.protocol.process.readThreadCounts
import dev.cdb.protocol.process.readThreadSnapshot
import dev.cdb.protocol.process.toJsonObject

internal const val KIND_PROCESS = "process"

private const val RUNTIME_FIELD = "runtime"
private const val MEMORY_FIELD = "memory"
private const val THREADS_FIELD = "threads"
private const val CPU_FIELD = "cpu"
private const val COMPOSE_FIELD = "compose"
private const val THREAD_DUMP_FIELD = "threadDump"

internal fun CommandResult.ProcessReport.toProcessJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_PROCESS.toJson(),
        RUNTIME_FIELD to runtime.toJsonObject(),
        MEMORY_FIELD to memory.toJsonObject(),
        THREADS_FIELD to threads.toJsonObject(),
        CPU_FIELD to cpu.toJsonObject(),
        COMPOSE_FIELD to compose.toJsonObject(),
        THREAD_DUMP_FIELD to threadDump?.map { thread -> thread.toJsonObject() }?.toJsonArray(),
    )

internal fun FieldReader.readProcessReport(): CommandResult.ProcessReport =
    CommandResult.ProcessReport(
        runtime = child(RUNTIME_FIELD).readRuntimeFacts(),
        memory = child(MEMORY_FIELD).readMemoryFacts(),
        threads = child(THREADS_FIELD).readThreadCounts(),
        cpu = child(CPU_FIELD).readCpuSample(),
        compose = child(COMPOSE_FIELD).readComposeVersions(),
        threadDump = childrenOrNull(THREAD_DUMP_FIELD)?.map { reader -> reader.readThreadSnapshot() },
    )
