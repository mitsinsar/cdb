package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LaunchToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes a jar launch through`() {
        tools.call(
            "launch",
            """{"jar":"app.jar","args":["--demo"],"jvmArgs":["-Xmx1g"],"env":{"MODE":"test"},"cwd":"/tmp",""" +
                """"name":"Demo","dataDir":"/data","until":"agent","timeoutMs":5000,"keepOnFailure":true}""",
        )

        val expected =
            LaunchRequest(
                jar = "app.jar",
                args = listOf("--demo"),
                jvmArgs = listOf("-Xmx1g"),
                env = mapOf("MODE" to "test"),
                cwd = "/tmp",
                name = "Demo",
                dataDir = "/data",
                until = LaunchUntil.AGENT,
                timeoutMs = 5000,
                keepOnFailure = true,
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads locale time zone and scale for launch`() {
        tools.call("launch", """{"jar":"app.jar","locale":"de-DE","timeZone":"Asia/Tokyo","scale":3}""")

        val expected =
            LaunchRequest(jar = "app.jar", locale = "de-DE", timeZone = "Asia/Tokyo", scale = ScaleSetting.Value(3.0))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `rejects a scale that is neither a number nor a string`() {
        val outcome = tools.call("launch", """{"jar":"app.jar","scale":true}""")

        assertEquals("\"scale\" must be a number or a string.", invalidMessageOf(outcome))
    }

    @Test
    fun `passes a command launch through`() {
        tools.call("launch", """{"command":["./run.sh","--fast"]}""")

        assertEquals(listOf(LaunchRequest(command = listOf("./run.sh", "--fast"))), tools.requests)
    }

    @Test
    fun `accepts gradle, task and gradleArgs`() {
        tools.call(
            "launch",
            """{"gradle":true,"task":":desktopApp:run","gradleArgs":["--offline"],"args":["--demo"]}""",
        )

        val expected =
            LaunchRequest(
                gradle = true,
                task = ":desktopApp:run",
                gradleArgs = listOf("--offline"),
                args = listOf("--demo"),
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `accepts bundle, ownRuntime and copy`() {
        tools.call("launch", """{"bundle":"/apps/My App.app","ownRuntime":true,"copy":true,"args":["--demo"]}""")

        val expected =
            LaunchRequest(bundle = "/apps/My App.app", ownRuntime = true, copy = true, args = listOf("--demo"))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `rejects an ownRuntime that is not a boolean`() {
        val outcome = tools.call("launch", """{"bundle":"/apps/App.app","ownRuntime":"yes"}""")

        assertEquals("\"ownRuntime\" must be a boolean.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a gradle that is not a boolean`() {
        val outcome = tools.call("launch", """{"gradle":"yes"}""")

        assertEquals("\"gradle\" must be a boolean.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects an unknown until`() {
        val outcome = tools.call("launch", """{"jar":"app.jar","until":"forever"}""")

        assertEquals("\"until\" must be one of agent, window.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects an env value that is not a string`() {
        val outcome = tools.call("launch", """{"jar":"app.jar","env":{"PORT":8080}}""")

        assertEquals("\"env\" must be an object of string values.", invalidMessageOf(outcome))
    }
}
