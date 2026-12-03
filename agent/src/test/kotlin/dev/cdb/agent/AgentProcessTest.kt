package dev.cdb.agent

import dev.cdb.agent.server.MAX_REQUEST_BYTES
import dev.cdb.protocol.request.COMMAND_ASSERT
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_SET
import dev.cdb.protocol.request.COMMAND_DOUBLE_TAP
import dev.cdb.protocol.request.COMMAND_DRAG
import dev.cdb.protocol.request.COMMAND_DUMP
import dev.cdb.protocol.request.COMMAND_FIND
import dev.cdb.protocol.request.COMMAND_HOVER
import dev.cdb.protocol.request.COMMAND_INFO
import dev.cdb.protocol.request.COMMAND_KEY
import dev.cdb.protocol.request.COMMAND_LOGS
import dev.cdb.protocol.request.COMMAND_LONG_PRESS
import dev.cdb.protocol.request.COMMAND_OPEN
import dev.cdb.protocol.request.COMMAND_PASTE
import dev.cdb.protocol.request.COMMAND_PROCESS
import dev.cdb.protocol.request.COMMAND_QUIT
import dev.cdb.protocol.request.COMMAND_RIGHT_CLICK
import dev.cdb.protocol.request.COMMAND_ROUTES
import dev.cdb.protocol.request.COMMAND_SCREENSHOT
import dev.cdb.protocol.request.COMMAND_SCROLL
import dev.cdb.protocol.request.COMMAND_SCROLL_UNTIL
import dev.cdb.protocol.request.COMMAND_STATE
import dev.cdb.protocol.request.COMMAND_TAP
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.request.COMMAND_WINDOW
import dev.cdb.protocol.request.COMMAND_WINDOWS
import dev.cdb.protocol.request.FEATURE_CLEAR_FIELD
import dev.cdb.protocol.request.FEATURE_DRAG_VIA
import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import dev.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

private const val ALIVE_CHECKS = 3
private const val ALIVE_CHECK_INTERVAL_MS = 200L

class AgentProcessTest {
    private val expectedInfo =
        CommandResult.InfoResult(
            System.getProperty("cdb.agentVersion"),
            windowCount = 0,
            commands =
                listOf(
                    COMMAND_INFO,
                    COMMAND_DUMP,
                    COMMAND_FIND,
                    COMMAND_ASSERT,
                    COMMAND_TAP,
                    COMMAND_SCREENSHOT,
                    COMMAND_WAIT,
                    COMMAND_TYPE,
                    COMMAND_KEY,
                    COMMAND_CLIPBOARD_GET,
                    COMMAND_CLIPBOARD_SET,
                    COMMAND_PASTE,
                    COMMAND_RIGHT_CLICK,
                    COMMAND_DOUBLE_TAP,
                    COMMAND_HOVER,
                    COMMAND_LONG_PRESS,
                    COMMAND_SCROLL,
                    COMMAND_SCROLL_UNTIL,
                    COMMAND_DRAG,
                    COMMAND_WINDOWS,
                    COMMAND_WINDOW,
                    COMMAND_LOGS,
                    COMMAND_QUIT,
                    COMMAND_PROCESS,
                    COMMAND_STATE,
                    COMMAND_ROUTES,
                    COMMAND_OPEN,
                ),
            isUiStarted = false,
            features =
                listOf(
                    FEATURE_SELECTOR_ROLE,
                    FEATURE_SELECTOR_REGEX,
                    FEATURE_ELEMENT_CHECKS,
                    FEATURE_SELECTOR_MARK,
                    FEATURE_SCREENSHOT_TREE,
                    FEATURE_CLEAR_FIELD,
                    FEATURE_DRAG_VIA,
                ),
        )

    @Test
    fun `writes a port file and answers info when loaded`(
        @TempDir workDirectory: Path,
    ) {
        startHost(workDirectory).use { host ->
            val response = AgentConnection(host.awaitPortFile()).use { connection -> connection.sendInfo(id = 1) }

            assertEquals(Response(1, Outcome.Success(expectedInfo)), response)
        }
    }

    @Test
    fun `lists process among the commands info announces`(
        @TempDir workDirectory: Path,
    ) {
        startHost(workDirectory).use { host ->
            val response = AgentConnection(host.awaitPortFile()).use { connection -> connection.sendInfo(id = 1) }

            val info = (response.outcome as Outcome.Success).result as CommandResult.InfoResult
            assertTrue(COMMAND_PROCESS in info.commands, "Commands: ${info.commands}")
        }
    }

    @Test
    fun `deletes the port file when the app exits`(
        @TempDir workDirectory: Path,
    ) {
        startHost(workDirectory).use { host ->
            host.awaitPortFile()

            val hasExited = host.stop()

            assertTrue(hasExited)
            assertFalse(Files.exists(host.portFilePath))
        }
    }

    @Test
    fun `keeps serving after a garbage line and an oversized line`(
        @TempDir workDirectory: Path,
    ) {
        startHost(workDirectory).use { host ->
            val portFile = host.awaitPortFile()
            val garbageConnection = AgentConnection(portFile)
            val oversizedConnection = AgentConnection(portFile)

            garbageConnection.sendBytes("garbage\n")
            val garbageResponse = garbageConnection.readResponse()
            val sameConnectionResponse = garbageConnection.sendInfo(id = 2)
            oversizedConnection.sendBytes("x".repeat(MAX_REQUEST_BYTES + 1))
            val oversizedResponse = oversizedConnection.readResponse()
            val isOversizedClosed = oversizedConnection.isClosedByAgent()
            val freshResponse = AgentConnection(portFile).use { connection -> connection.sendInfo(id = 3) }

            assertInstanceOf(AgentError.BadRequest::class.java, (garbageResponse.outcome as Outcome.Failure).error)
            assertEquals(Response(2, Outcome.Success(expectedInfo)), sameConnectionResponse)
            assertInstanceOf(AgentError.BadRequest::class.java, (oversizedResponse.outcome as Outcome.Failure).error)
            assertTrue(isOversizedClosed)
            assertEquals(Response(3, Outcome.Success(expectedInfo)), freshResponse)
            garbageConnection.close()
            oversizedConnection.close()
        }
    }

    @Test
    fun `closes the connection after a request with the wrong token`(
        @TempDir workDirectory: Path,
    ) {
        startHost(workDirectory).use { host ->
            AgentConnection(host.awaitPortFile().copy(token = "wrong-token")).use { connection ->
                val response = connection.sendInfo(id = 4)
                val isClosed = connection.isClosedByAgent()

                assertEquals(Response(4, Outcome.Failure(AgentError.Unauthorized)), response)
                assertTrue(isClosed)
            }
        }
    }

    @Test
    fun `closes the connection after a wrong token even when the command is unknown`(
        @TempDir workDirectory: Path,
    ) {
        startHost(workDirectory).use { host ->
            AgentConnection(host.awaitPortFile()).use { connection ->
                connection.sendBytes("""{"id":5,"token":"wrong-token","protocolVersion":1,"command":"fly"}""" + "\n")
                val response = connection.readResponse()
                val isClosed = connection.isClosedByAgent()

                assertEquals(Response(5, Outcome.Failure(AgentError.Unauthorized)), response)
                assertTrue(isClosed)
            }
        }
    }

    @Test
    fun `keeps the app running when cdb home is not writable`(
        @TempDir workDirectory: Path,
    ) {
        val readOnlyHome = Files.createDirectory(workDirectory.resolve("read-only-home"))
        Files.setPosixFilePermissions(readOnlyHome, PosixFilePermissions.fromString("r-x------"))

        HostProcess.start(readOnlyHome, workDirectory.resolve("stderr.txt")).use { host ->
            val hasReported = host.awaitStderrContaining("cdb:")
            val aliveChecks = List(ALIVE_CHECKS) { host.awaitAliveFor(ALIVE_CHECK_INTERVAL_MS) }

            assertTrue(hasReported)
            assertEquals(List(ALIVE_CHECKS) { true }, aliveChecks)
            assertFalse(Files.exists(host.portFilePath))
        }
    }

    private fun startHost(workDirectory: Path): HostProcess =
        HostProcess.start(Files.createDirectory(workDirectory.resolve("cdb-home")), workDirectory.resolve("stderr.txt"))
}
