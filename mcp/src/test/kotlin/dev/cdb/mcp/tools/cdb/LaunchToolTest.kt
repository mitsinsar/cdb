package dev.cdb.mcp.tools.cdb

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
    fun `passes a command launch through`() {
        tools.call("launch", """{"command":["./run.sh","--fast"]}""")

        assertEquals(listOf(LaunchRequest(command = listOf("./run.sh", "--fast"))), tools.requests)
    }

    @Test
    fun `requires exactly one way to start the app`() {
        val outcome = tools.call("launch", """{"jar":"app.jar","command":["./run.sh"]}""")

        assertEquals(
            "Give exactly one of \"jar\", \"classpath\" with \"main\", or \"command\".",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `requires main with classpath`() {
        val outcome = tools.call("launch", """{"classpath":"lib/*"}""")

        assertEquals("\"classpath\" and \"main\" go together; give both.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects args with a command`() {
        val outcome = tools.call("launch", """{"command":["./run.sh"],"args":["--demo"]}""")

        assertEquals("\"args\" only goes with \"jar\" or \"classpath\" and \"main\".", invalidMessageOf(outcome))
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
