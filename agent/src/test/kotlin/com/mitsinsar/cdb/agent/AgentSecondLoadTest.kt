package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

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

    @Test
    fun `keeps one server when a copy of the agent jar at another path is attached`(
        @TempDir home: Path,
        @TempDir otherHome: Path,
        @TempDir copyFolder: Path,
    ) {
        val copiedJar = Files.copy(Path.of(agentJar), copyFolder.resolve("copied-agent.jar"))
        HostProcess.start(home, home.resolve("stderr.txt")).use { host ->
            val first = host.awaitPortFile()

            attachAgent(host.pid, copiedJar.toString(), attachOptions(otherHome))

            assertTrue(host.awaitStderrContaining("agent already running"))
            assertEquals(first, host.awaitPortFile())
            assertFalse(Files.exists(PortFileLocation.pathFor(otherHome, host.pid)))
        }
    }
}
