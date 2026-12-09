package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.server.MAX_REQUEST_BYTES
import com.mitsinsar.cdb.protocol.request.COMMAND_ASSERT
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_SET
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CANCEL
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CHOOSE
import com.mitsinsar.cdb.protocol.request.COMMAND_DOUBLE_TAP
import com.mitsinsar.cdb.protocol.request.COMMAND_DRAG
import com.mitsinsar.cdb.protocol.request.COMMAND_DUMP
import com.mitsinsar.cdb.protocol.request.COMMAND_FIND
import com.mitsinsar.cdb.protocol.request.COMMAND_HOVER
import com.mitsinsar.cdb.protocol.request.COMMAND_INFO
import com.mitsinsar.cdb.protocol.request.COMMAND_KEY
import com.mitsinsar.cdb.protocol.request.COMMAND_LOGS
import com.mitsinsar.cdb.protocol.request.COMMAND_LONG_PRESS
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU_INVOKE
import com.mitsinsar.cdb.protocol.request.COMMAND_OPEN
import com.mitsinsar.cdb.protocol.request.COMMAND_PASTE
import com.mitsinsar.cdb.protocol.request.COMMAND_PROCESS
import com.mitsinsar.cdb.protocol.request.COMMAND_QUIT
import com.mitsinsar.cdb.protocol.request.COMMAND_RIGHT_CLICK
import com.mitsinsar.cdb.protocol.request.COMMAND_ROUTES
import com.mitsinsar.cdb.protocol.request.COMMAND_SCREENSHOT
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL_TO
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL_UNTIL
import com.mitsinsar.cdb.protocol.request.COMMAND_STATE
import com.mitsinsar.cdb.protocol.request.COMMAND_TAP
import com.mitsinsar.cdb.protocol.request.COMMAND_TYPE
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOW
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS
import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import com.mitsinsar.cdb.protocol.request.FEATURE_TARGET_WAIT
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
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
                    COMMAND_SCROLL_TO,
                    COMMAND_SCROLL_UNTIL,
                    COMMAND_DRAG,
                    COMMAND_WINDOWS,
                    COMMAND_WINDOW,
                    COMMAND_DIALOG_CHOOSE,
                    COMMAND_DIALOG_CANCEL,
                    COMMAND_MENU,
                    COMMAND_MENU_INVOKE,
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
                    FEATURE_TARGET_WAIT,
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

            val hasExited = host.exitNormally()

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
