package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentProperties
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class AgentConfigTest {
    private val defaults = ConfigDefaults(Path.of("/default"), "com.example.MainKt --x", "1.2")
    private val noProperties: (String) -> String? = { null }

    @Test
    fun `prefers the argument home over the property`() {
        val properties = mapOf(AgentProperties.HOME to "/property")

        val config = configFromArguments(AgentArguments(cdbHome = "/argument"), properties::get, defaults)

        assertEquals(Path.of("/argument"), config.cdbHome)
    }

    @Test
    fun `falls back to the property and then the default home`() {
        val properties = mapOf(AgentProperties.HOME to "/property")

        val fromProperty = configFromArguments(AgentArguments(), properties::get, defaults)
        val fromDefault = configFromArguments(AgentArguments(), noProperties, defaults)

        val expected = listOf(Path.of("/property"), Path.of("/default"))
        assertEquals(expected, listOf(fromProperty.cdbHome, fromDefault.cdbHome))
    }

    @Test
    fun `names the app from the java command when neither names it`() {
        val config = configFromArguments(AgentArguments(), noProperties, defaults)

        assertEquals("MainKt", config.appName)
    }

    @Test
    fun `marks a config from arguments as attached`() {
        val config = configFromArguments(AgentArguments(name = "Notes"), noProperties, defaults)

        assertTrue(config.isAttached)
        assertEquals("Notes", config.appName)
    }

    @Test
    fun `takes the launch id from the attach arguments`() {
        val properties = mapOf(AgentProperties.LAUNCH_ID to "from-property")

        val config = configFromArguments(AgentArguments(launchId = "from-arguments"), properties::get, defaults)

        assertEquals("from-arguments", config.launchId)
    }

    @Test
    fun `falls back to the launch id property when the arguments have none`() {
        val properties = mapOf(AgentProperties.LAUNCH_ID to "from-property")

        val config = configFromArguments(AgentArguments(), properties::get, defaults)

        assertEquals("from-property", config.launchId)
    }

    @Test
    fun `rejects unreadable arguments`() {
        val error = assertThrows(IllegalArgumentException::class.java) { AgentConfig.fromAgentArguments("home=/h") }

        assertTrue(error.message.orEmpty().startsWith("unreadable agent arguments"), error.message)
    }
}
