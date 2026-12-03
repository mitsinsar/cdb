package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

internal val bundledAgentJar: Path = Path.of(System.getProperty("cdb.agentJar"))

class AgentJarReleaseTest {
    @Test
    fun `reads Java 11 from the bundled agent jar`() {
        assertEquals(11, agentJarRelease(bundledAgentJar))
    }
}
