package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentArgumentsCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val UNREADABLE_OPTIONS = "home=/x"
private const val SURVIVAL_CHECK_MS = 500L

internal val agentJar: String = System.getProperty("cdb.agentJar")

internal fun attachOptions(home: Path): String = AgentArgumentsCodec.encode(AgentArguments(cdbHome = home.toString()))

class AgentAttachTest {
    @Test
    fun `writes an attached port file when loaded into a running JVM`(
        @TempDir home: Path,
    ) {
        HostProcess.startWithoutAgent(home, home.resolve("stderr.txt")).use { host ->
            attachAgent(host.pid, agentJar, attachOptions(home))

            val portFile = host.awaitPortFile()

            assertTrue(portFile.isAttached)
            assertEquals(host.pid, portFile.pid)
        }
    }

    @Test
    fun `keeps the host running when the arguments are unreadable`(
        @TempDir home: Path,
    ) {
        HostProcess.startWithoutAgent(home, home.resolve("stderr.txt")).use { host ->
            attachAgent(host.pid, agentJar, UNREADABLE_OPTIONS)

            assertTrue(host.awaitStderrContaining("cdb: agent not started"))
            assertFalse(Files.exists(host.portFilePath))
            assertTrue(host.awaitAliveFor(SURVIVAL_CHECK_MS))
        }
    }
}
