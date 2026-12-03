package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.StepOutcome
import com.mitsinsar.cdb.cli.step.stepLabel
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

private const val FILE_NAME = "login.cdb"

class RunPrinterTest {
    @Test
    fun `writes every field of a passing run`() {
        val result =
            RunResult(
                stepCount = 1,
                ran = listOf(ranStep(2, listOf("tap", "Save"), StepOutcome(0, listOf("""{"x":1}"""), emptyList(), 96))),
                exitCode = 0,
                durationMs = 120,
            )

        val text = runJson(FILE_NAME, result).toJsonText()

        val expected =
            """{"file":"login.cdb","stepCount":1,"exitCode":0,"durationMs":120,"steps":[""" +
                """{"line":2,"step":"tap Save","exitCode":0,"durationMs":96,"output":[{"x":1}],"stderr":[]}]}"""
        assertEquals(expected, text)
    }

    @Test
    fun `lists only the steps that ran`() {
        val failed = StepOutcome(1, emptyList(), listOf("Timed out after 15s"), 15_012)
        val result = RunResult(stepCount = 9, ran = listOf(ranStep(7, listOf("wait", "Welcome"), failed)), 1, 15_100)

        val text = runJson(FILE_NAME, result).toJsonText()

        val expected =
            """{"file":"login.cdb","stepCount":9,"exitCode":1,"durationMs":15100,"steps":[""" +
                """{"line":7,"step":"wait Welcome","exitCode":1,"durationMs":15012,"output":[],""" +
                """"stderr":["Timed out after 15s"]}]}"""
        assertEquals(expected, text)
    }

    @Test
    fun `parses each json line of a step's output`() {
        val outcome = StepOutcome(0, listOf("""{"level":"info"}""", """{"level":"warn"}"""), emptyList(), 5)

        val text = runJson(FILE_NAME, RunResult(1, listOf(ranStep(1, listOf("logcat"), outcome)), 0, 5)).toJsonText()

        assertEquals(true, text.contains(""""output":[{"level":"info"},{"level":"warn"}]"""), text)
    }

    @Test
    fun `keeps a line that is not json as a string`() {
        val outcome = StepOutcome(0, listOf("Usage: cdb tap [<options>] [<text>]"), emptyList(), 5)

        val text =
            runJson(
                FILE_NAME,
                RunResult(1, listOf(ranStep(1, listOf("tap", "--help"), outcome)), 0, 5),
            ).toJsonText()

        assertEquals(true, text.contains(""""output":["Usage: cdb tap [<options>] [<text>]"]"""), text)
    }

    @Test
    fun `hides the typed text in the step field`() {
        val outcome = StepOutcome(0, emptyList(), emptyList(), 5)
        val words = listOf("type", "zebra-secret-42", "--into", "Password")

        val text = runJson(FILE_NAME, RunResult(1, listOf(ranStep(1, words, outcome)), 0, 5)).toJsonText()

        assertEquals(true, text.contains(""""step":"type (text hidden)""""), text)
        assertFalse(text.contains("zebra-secret-42"), text)
    }

    private fun ranStep(
        line: Int,
        words: List<String>,
        outcome: StepOutcome,
    ): RanStep = RanStep(ScriptStep(line, words, stepLabel(words)), outcome)
}
