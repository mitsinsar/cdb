package dev.cdb.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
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
}
