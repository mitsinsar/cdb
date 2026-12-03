package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.agent.AgentConnection
import com.mitsinsar.cdb.agent.HostProcess
import com.mitsinsar.cdb.agent.HostSpec
import com.mitsinsar.cdb.protocol.request.COMMAND_LOGS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.LOGS_MAX_LIMIT
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.LogEntry
import com.mitsinsar.cdb.protocol.response.LogLevel
import com.mitsinsar.cdb.protocol.response.LogSource
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

private const val ECHO_HOST_MAIN_CLASS = "com.mitsinsar.cdb.agent.EchoHost"
private const val NON_ASCII_TEXT = "héllo ✓"
private const val AWT_TOOLKIT_CLASS = "java.awt.Toolkit "

class LogsProcessTest {
    private var nextRequestId = 1L

    @Test
    fun `lists logs among its commands`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { _, connection ->
            val info = successOf(connection.sendInfo(id = nextRequestId++).outcome) as CommandResult.InfoResult

            assertTrue(COMMAND_LOGS in info.commands)
        }
    }

    @Test
    fun `records nothing before the first logs request`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { host, connection ->
            host.sendAndAwait("out early", "out")

            val batch = readLogs(connection)

            assertTrue(batch.isNewCapture)
            assertFalse(batch.entries.any { entry -> entry.message.contains("early") })
        }
    }

    @Test
    fun `records stdout and stderr lines after arming`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { host, connection ->
            readLogs(connection)
            host.sendAndAwait("out hello-out", "out")
            host.sendAndAwait("err hello-err", "err")

            val lines = readLogs(connection).entries.map { entry -> entry.source to entry.message }

            assertTrue(LogSource.STDOUT to "hello-out" in lines)
            assertTrue(LogSource.STDERR to "hello-err" in lines)
        }
    }

    @Test
    fun `records a logging record once`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { host, connection ->
            readLogs(connection)
            host.sendAndAwait("jul hello-jul", "jul")

            val entries = readLogs(connection).entries
            val record = entries.single { entry -> entry.source == LogSource.JUL }

            assertEquals(
                listOf(LogLevel.WARN, "echo", "hello-jul"),
                listOf(record.level, record.logger, record.message),
            )
            assertFalse(entries.any { entry -> entry.isStderrContaining("hello-jul") })
        }
    }

    @Test
    fun `records an uncaught exception once with its stack trace`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { host, connection ->
            readLogs(connection)
            host.sendAndAwait("throw boom", "throw")

            val entries = readLogs(connection).entries
            val uncaught = entries.single { entry -> entry.source == LogSource.UNCAUGHT }

            assertEquals("echo-thrower", uncaught.thread)
            assertTrue(uncaught.stackTrace.orEmpty().contains("IllegalStateException: boom"))
            assertFalse(entries.any { entry -> entry.isStderrContaining("boom") })
            assertTrue(host.awaitStderrContaining("Exception in thread \"echo-thrower\""))
        }
    }

    @Test
    fun `still runs the host's own uncaught handler`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { host, connection ->
            host.sendAndAwait("handler", "handler")
            readLogs(connection)

            host.sendAndAwait("throw x", "throw")

            assertTrue(host.awaitStderrContaining("previous handler ran"))
        }
    }

    @Test
    fun `leaves the host's stdout unchanged`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { host, connection ->
            val expectedLine = "$NON_ASCII_TEXT${System.lineSeparator()}"
            host.send("out $NON_ASCII_TEXT")
            assertTrue(host.awaitStdoutContaining(expectedLine))
            readLogs(connection)

            host.send("out $NON_ASCII_TEXT")
            assertTrue(host.awaitStdoutContaining(expectedLine.repeat(2)))

            assertArrayEquals(expectedLine.repeat(2).toByteArray(StandardCharsets.UTF_8), host.readStdoutBytes())
        }
    }

    @Test
    fun `answers before the UI starts`(
        @TempDir workDirectory: Path,
    ) {
        withEchoHost(workDirectory) { _, connection ->
            val info = successOf(connection.sendInfo(id = nextRequestId++).outcome) as CommandResult.InfoResult

            val batch = readLogs(connection)

            assertFalse(info.isUiStarted)
            assertTrue(batch.isNewCapture)
        }
    }

    @Test
    fun `loads no AWT class to answer a logs request`(
        @TempDir workDirectory: Path,
    ) {
        val classLog = workDirectory.resolve("classes.log")
        withEchoHost(workDirectory, listOf("-Xlog:class+load=info:file=$classLog")) { _, connection ->
            readLogs(connection)

            val loadedClasses = Files.readString(classLog)

            assertTrue(loadedClasses.contains(LogCapture::class.java.name), "The class log missed the capture")
            assertFalse(loadedClasses.contains(AWT_TOOLKIT_CLASS))
        }
    }

    private fun withEchoHost(
        workDirectory: Path,
        test: (HostProcess, AgentConnection) -> Unit,
    ) {
        withEchoHost(workDirectory, emptyList(), test)
    }

    private fun withEchoHost(
        workDirectory: Path,
        jvmArguments: List<String>,
        test: (HostProcess, AgentConnection) -> Unit,
    ) {
        val cdbHome = Files.createDirectory(workDirectory.resolve("cdb-home"))
        val spec = HostSpec(ECHO_HOST_MAIN_CLASS, workDirectory.resolve("stdout.txt"), jvmArguments)
        HostProcess.start(cdbHome, workDirectory.resolve("stderr.txt"), spec).use { host ->
            AgentConnection(host.awaitPortFile()).use { connection -> test(host, connection) }
        }
    }

    private fun readLogs(connection: AgentConnection): CommandResult.LogBatch {
        val response = connection.send(nextRequestId++, Command.Logs(after = 0, limit = LOGS_MAX_LIMIT))
        return successOf(response.outcome) as CommandResult.LogBatch
    }

    private fun successOf(outcome: Outcome): CommandResult {
        check(outcome is Outcome.Success) { "The agent failed: $outcome" }
        return outcome.result
    }

    private fun HostProcess.sendAndAwait(
        line: String,
        commandWord: String,
    ) {
        send(line)
        check(awaitStderrContaining("done $commandWord")) { "The host did not finish \"$line\"" }
    }

    private fun LogEntry.isStderrContaining(text: String): Boolean =
        source == LogSource.STDERR && message.contains(text)
}
