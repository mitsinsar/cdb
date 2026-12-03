package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.agent.AgentConnection
import com.mitsinsar.cdb.agent.HostProcess
import com.mitsinsar.cdb.agent.HostSpec
import com.mitsinsar.cdb.protocol.process.ThreadState
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val BLOCKED_HOST_MAIN_CLASS = "com.mitsinsar.cdb.agent.BlockedEventThreadHost"
private const val SLEEPING_HOST_MAIN_CLASS = "com.mitsinsar.cdb.agent.SleepingHost"
private const val EVENT_THREAD_NAME_PREFIX = "AWT-EventQueue-"

class ProcessCommandProcessTest {
    @Test
    fun `answers process info while the event thread is blocked`(
        @TempDir workDirectory: Path,
    ) {
        withHost(workDirectory, BLOCKED_HOST_MAIN_CLASS) { host, connection ->
            check(host.awaitStdoutContaining("blocked")) { "The host never blocked its event thread" }

            val report = readProcess(connection, withThreads = true)

            val eventThread =
                report.threadDump.orEmpty().single { thread ->
                    thread.name.startsWith(
                        EVENT_THREAD_NAME_PREFIX,
                    )
                }
            assertTrue(eventThread.state == ThreadState.WAITING, "Event thread: $eventThread")
            assertTrue(
                eventThread.frames.any { frame ->
                    frame.contains("BlockedEventThreadHost")
                },
                "Frames: ${eventThread.frames}",
            )
        }
    }

    @Test
    fun `answers process info in a host with no window`(
        @TempDir workDirectory: Path,
    ) {
        withHost(workDirectory, SLEEPING_HOST_MAIN_CLASS) { _, connection ->
            val report = readProcess(connection, withThreads = false)

            assertTrue(report.memory.heap.usedBytes > 0, "Heap: ${report.memory.heap}")
            assertNull(report.compose.compose)
        }
    }

    private fun withHost(
        workDirectory: Path,
        mainClass: String,
        test: (HostProcess, AgentConnection) -> Unit,
    ) {
        val cdbHome = Files.createDirectory(workDirectory.resolve("cdb-home"))
        val spec = HostSpec(mainClass, workDirectory.resolve("stdout.txt"))
        HostProcess.start(cdbHome, workDirectory.resolve("stderr.txt"), spec).use { host ->
            AgentConnection(host.awaitPortFile()).use { connection -> test(host, connection) }
        }
    }

    private fun readProcess(
        connection: AgentConnection,
        withThreads: Boolean,
    ): CommandResult.ProcessReport {
        val outcome = connection.send(id = 1, Command.ProcessInfo(withThreads)).outcome
        check(outcome is Outcome.Success) { "The agent failed: $outcome" }
        return outcome.result as CommandResult.ProcessReport
    }
}
