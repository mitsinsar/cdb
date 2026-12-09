package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.launch.LaunchText
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentArgumentsCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

private const val TIMEOUT_MS = 15_000L
private const val LONG_NAME_LENGTH = 2_000

class AttachSpecTest {
    private val agent = Path.of("/opt/cdb/cdb-agent.jar").toAbsolutePath()
    private val home = Path.of("/home/me/.cdb").toAbsolutePath()

    @Test
    fun `refuses an attach without an app`() {
        val choice = chooseAttachSpec(requested(query = null), bundledAgent = agent, cdbHome = home)

        assertEquals(AttachSpecChoice.Invalid(AttachTargetText.NO_APP), choice)
    }

    @Test
    fun `refuses an attach without an agent jar`() {
        val choice = chooseAttachSpec(requested(), bundledAgent = null, cdbHome = home)

        assertEquals(AttachSpecChoice.Invalid(LaunchText.NO_AGENT), choice)
    }

    @Test
    fun `refuses an agent path with an equals sign`() {
        val odd = Path.of("/opt/a=b/cdb-agent.jar").toAbsolutePath()

        val choice = chooseAttachSpec(requested(agent = odd), bundledAgent = agent, cdbHome = home)

        assertEquals(AttachSpecChoice.Invalid(AttachText.agentPathHasEquals(odd.toString())), choice)
    }

    @Test
    fun `refuses arguments over the jvm limit`() {
        val choice = chooseAttachSpec(requested(name = "n".repeat(LONG_NAME_LENGTH)), agent, home)

        assertTrue(choice is AttachSpecChoice.Invalid, "Choice: $choice")
        assertTrue((choice as AttachSpecChoice.Invalid).problem.contains("over the JVM's limit of 1024"))
    }

    @Test
    fun `encodes the cdb home and the name`() {
        val choice = chooseAttachSpec(requested(name = "Notes"), bundledAgent = agent, cdbHome = home)

        val spec = (choice as AttachSpecChoice.Built).spec
        val decoded = AgentArgumentsCodec.decode(spec.options)
        assertEquals(DecodeResult.Decoded(AgentArguments(home.toString(), "Notes")), decoded)
        assertEquals(agent, spec.agentJar)
    }

    private fun requested(
        query: String? = "Notes",
        name: String? = null,
        agent: Path? = null,
    ): RequestedAttach = RequestedAttach(query, name, agent, TIMEOUT_MS)
}
