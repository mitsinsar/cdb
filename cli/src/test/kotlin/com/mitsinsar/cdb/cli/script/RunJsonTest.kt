package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.MISSPELLED_SAVE
import com.mitsinsar.cdb.cli.step.SentCommand
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class RunJsonTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val harness by lazy { RunCommandHarness(home, folder) }

    @Test
    fun `prints one json report and exits with the failing step's code`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap Save", "tap $MISSPELLED_SAVE", "tap Save")

        val result = harness.run(script, "--json")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val report = assertInstanceOf(JsonParseResult.Parsed::class.java, parseJson(result.stdout.trimEnd())).value
        val fields = assertInstanceOf(JsonObject::class.java, report).fields
        assertEquals(1, result.stdout.lines().count { line -> line.isNotEmpty() })
        assertEquals(listOf(1, 2), stepLines(fields))
        assertEquals(JsonNumber(1.0), fields["exitCode"])
    }

    @Test
    fun `passes a step's stderr through and into the report`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap $MISSPELLED_SAVE")

        val result = harness.run(script, "--json")

        val stepError = result.stderr.trimEnd()
        assertTrue(stepError.startsWith("No element"), result.stderr)
        assertTrue(result.stdout.contains(""""stderr":[${JsonString(stepError).toJsonText()}]"""), result.stdout)
    }

    @Test
    fun `prints nothing on stdout when a line is unusable`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap Save", "tap --att 1,2")

        val result = harness.run(script, "--json")

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals(emptyList<SentCommand>(), harness.agent.sent)
    }

    private fun stepLines(fields: Map<String, JsonValue>): List<Int> {
        val steps = assertInstanceOf(JsonArray::class.java, fields["steps"]).items
        return steps.map { step ->
            val line = assertInstanceOf(JsonObject::class.java, step).fields["line"]
            assertInstanceOf(JsonNumber::class.java, line).value.toInt()
        }
    }
}
