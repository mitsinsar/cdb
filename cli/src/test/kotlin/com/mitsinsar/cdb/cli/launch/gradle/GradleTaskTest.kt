package com.mitsinsar.cdb.cli.launch.gradle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class GradleTaskTest {
    @Test
    fun `parses a bare task name without a project`() {
        val parsed = parseGradleTask("run")

        assertEquals(GradleTaskParse.Parsed(GradleTask(projectPath = null, name = "run")), parsed)
    }

    @Test
    fun `parses a root task path into the root project`() {
        val parsed = parseGradleTask(":run")

        assertEquals(GradleTaskParse.Parsed(GradleTask(projectPath = ":", name = "run")), parsed)
    }

    @Test
    fun `parses a task path into its project and name`() {
        val parsed = parseGradleTask(":apps:desktopApp:run")

        assertEquals(GradleTaskParse.Parsed(GradleTask(projectPath = ":apps:desktopApp", name = "run")), parsed)
    }

    @Test
    fun `refuses a task list`() {
        val parsed = parseGradleTask("run,runDemo")

        assertTrue(parsed is GradleTaskParse.Invalid, "Parsed: $parsed")
    }

    @Test
    fun `refuses a task ending in a colon without the relative path hint`() {
        val parsed = parseGradleTask("run:")

        assertEquals(GradleTaskParse.Invalid(GradleLaunchText.notOneTask("run:")), parsed)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "run demo", ":desktopApp:", "::run", "desktopApp:run", "run:"])
    fun `refuses text that is not one exact task name or path`(text: String) {
        val parsed = parseGradleTask(text)

        assertTrue(parsed is GradleTaskParse.Invalid, "Parsed: $parsed")
    }
}
