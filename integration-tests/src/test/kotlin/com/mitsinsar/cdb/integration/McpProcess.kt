package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.parseJson
import java.io.BufferedWriter
import java.nio.file.Path
import java.util.Collections
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val CLI_PROPERTY = "cdb.cli"
const val MCP_ANSWER_TIMEOUT_MS = 60_000L
private const val EXIT_TIMEOUT_MS = 30_000L
private const val STDERR_FILE_NAME = "cdb-mcp.stderr"

private sealed interface StdoutEvent {
    data class Line(
        val text: String,
    ) : StdoutEvent

    data object End : StdoutEvent
}

class McpProcess private constructor(
    private val process: Process,
) : AutoCloseable {
    private val input: BufferedWriter = process.outputStream.bufferedWriter(Charsets.UTF_8)
    private val events = LinkedBlockingQueue<StdoutEvent>()
    private val received = Collections.synchronizedList(mutableListOf<String>())
    private var nextId = 1

    init {
        thread(isDaemon = true, name = "cdb-mcp-stdout") { readStdout() }
    }

    fun request(
        method: String,
        paramsJson: String = "{}",
    ): JsonObject {
        val id = nextId++
        send("""{"jsonrpc":"2.0","id":$id,"method":"$method","params":$paramsJson}""")
        val answer = parseObject(checkNotNull(nextLine()) { "cdb mcp closed stdout before answering $method" })
        check((answer.fields["id"] as? JsonNumber)?.value == id.toDouble()) { "Answer to request $id: $answer" }
        return answer
    }

    fun callTool(
        name: String,
        argumentsJson: String = "{}",
    ): JsonObject {
        val answer = request("tools/call", """{"name":"$name","arguments":$argumentsJson}""")
        return answer.fields["result"] as? JsonObject ?: error("tools/call $name answered without a result: $answer")
    }

    fun send(line: String) {
        input.write(line)
        input.newLine()
        input.flush()
    }

    fun closeInput() {
        input.close()
    }

    fun stdoutLines(): List<String> = synchronized(received) { received.toList() }

    fun linesUntilEnd(): List<String> = generateSequence { nextLine() }.toList()

    fun terminate() {
        process.descendants().forEach(ProcessHandle::destroy)
        process.destroy()
    }

    fun awaitExitCode(): Int? {
        if (!process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return null
        return process.exitValue()
    }

    override fun close() {
        process.descendants().forEach(ProcessHandle::destroy)
        process.destroy()
        if (process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return
        process.descendants().forEach(ProcessHandle::destroyForcibly)
        process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    private fun nextLine(): String? =
        when (val event = events.poll(MCP_ANSWER_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
            is StdoutEvent.Line -> event.text
            StdoutEvent.End -> null.also { events.put(StdoutEvent.End) }
            null -> error("cdb mcp wrote nothing within $MCP_ANSWER_TIMEOUT_MS ms")
        }

    private fun readStdout() {
        process.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                received.add(line)
                events.put(StdoutEvent.Line(line))
            }
        }
        events.put(StdoutEvent.End)
    }

    companion object {
        fun start(cdbHome: Path): McpProcess {
            val cli = checkNotNull(System.getProperty(CLI_PROPERTY)) { "System property $CLI_PROPERTY is not set" }
            val builder = ProcessBuilder(cli, "mcp").redirectError(cdbHome.resolve(STDERR_FILE_NAME).toFile())
            builder.environment()["CDB_HOME"] = cdbHome.toString()
            builder.environment()["JAVA_HOME"] = System.getProperty("java.home")
            return McpProcess(builder.start())
        }
    }
}

fun parseObject(line: String): JsonObject {
    val parsed = parseJson(line) as? JsonParseResult.Parsed ?: error("Not JSON: $line")
    return parsed.value as? JsonObject ?: error("Not a JSON object: $line")
}
