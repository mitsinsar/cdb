package dev.cdb.agent

import dev.cdb.protocol.discovery.AgentArguments
import dev.cdb.protocol.discovery.AgentArgumentsCodec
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

class AgentSecondLoadTest {
    @Test
    fun `keeps the first server when attached twice`(
        @TempDir home: Path,
    ) {
        HostProcess.startWithoutAgent(home, home.resolve("stderr.txt")).use { host ->
            attachAgent(host.pid, agentJar, attachOptions(home))
            val first = host.awaitPortFile()

            attachAgent(host.pid, agentJar, attachOptions(home))

            assertTrue(host.awaitStderrContaining("agent already running"))
            assertEquals(first, host.awaitPortFile())
        }
    }

    @Test
    fun `ignores a second load after premain`(
        @TempDir home: Path,
    ) {
        HostProcess.start(home, home.resolve("stderr.txt")).use { host ->
            val first = host.awaitPortFile()

            attachAgent(host.pid, agentJar, attachOptions(home))

            assertTrue(host.awaitStderrContaining("agent already running"))
            assertEquals(first, host.awaitPortFile())
        }
    }
}
