package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.assumePathsCanHoldDoubleQuotes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class AgentJarLocatorTest {
    @TempDir
    lateinit var install: Path

    @Test
    fun `finds the agent next to the cli install`() {
        val cliJar = installFile("lib/cli.jar")
        val agentJar = installFile("agent/cdb-agent.jar")

        assertEquals(agentJar, locateBundledAgent(cliJar))
    }

    @Test
    fun `finds nothing when the install has no agent folder`() {
        val cliJar = installFile("lib/cli.jar")

        assertNull(locateBundledAgent(cliJar))
    }

    @Test
    fun `finds nothing when the cli jar is not in a lib folder`() {
        val cliJar = installFile("build/cli.jar")
        installFile("agent/cdb-agent.jar")

        assertNull(locateBundledAgent(cliJar))
    }

    @Test
    fun `reports a problem when the agent path holds a double quote`() {
        assumePathsCanHoldDoubleQuotes()
        val problem = agentPathProblem(Path.of("/opt/my \"agent\"/cdb-agent.jar"))

        assertEquals(LaunchText.agentPathHasQuote("/opt/my \"agent\"/cdb-agent.jar"), problem)
    }

    @Test
    fun `reports no problem for an agent path with spaces`() {
        assertNull(agentPathProblem(Path.of("/opt/my agent/cdb-agent.jar")))
    }

    private fun installFile(relativePath: String): Path {
        val file = install.resolve(relativePath)
        Files.createDirectories(file.parent)
        return Files.createFile(file)
    }
}
