package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val APP_LABEL = "Notes (pid 101)"

class CheckFailedTextTest {
    private val button = sampleNode(name = "Save")
    private val volume = button.copy(role = "text", name = "Volume", value = "45")

    @Test
    fun `says what value was found`() {
        val error = AgentError.CheckFailed(ElementCheck.HasValue("50", TextMatch.EXACT), volume)

        assertEquals(
            "Expected text \"Volume\" in $APP_LABEL to have value \"50\", found \"45\"",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says the element has no value`() {
        val error = AgentError.CheckFailed(ElementCheck.HasValue("50", TextMatch.EXACT), volume.copy(value = null))

        assertEquals(
            "Expected text \"Volume\" in $APP_LABEL to have value \"50\", but it has no value",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `describes a contained value`() {
        val error = AgentError.CheckFailed(ElementCheck.HasValue("5", TextMatch.CONTAINS), volume)

        assertEquals(
            "Expected text \"Volume\" in $APP_LABEL to have a value containing \"5\", found \"45\"",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `describes a value pattern`() {
        val error = AgentError.CheckFailed(ElementCheck.HasValue("^5", TextMatch.REGEX), volume)

        assertEquals(
            "Expected text \"Volume\" in $APP_LABEL to have a value matching \"^5\", found \"45\"",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says a button is enabled when it was expected disabled`() {
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.ENABLED, false), button)

        assertEquals(
            "Expected push button \"Save\" in $APP_LABEL to be disabled, but it is enabled",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says an element is not focused when it was expected focused`() {
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.FOCUSED, true), button)

        assertEquals(
            "Expected push button \"Save\" in $APP_LABEL to be focused, but it is not focused",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says an element is checked when it was expected unchecked`() {
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.CHECKED, false), button)

        assertEquals(
            "Expected push button \"Save\" in $APP_LABEL to be unchecked, but it is checked",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says an element is not mixed when it was expected mixed`() {
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.MIXED, true), button)

        assertEquals(
            "Expected push button \"Save\" in $APP_LABEL to be mixed, but it is not mixed",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says a mixed box is mixed when it was expected checked`() {
        val mixedBox = sampleNode(name = "Select all").copy(role = "check box", states = setOf(NodeState.MIXED))
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.CHECKED, true), mixedBox)

        assertEquals(
            "Expected check box \"Select all\" in $APP_LABEL to be checked, but it is mixed",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says an element is not unchecked when it was expected unchecked`() {
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.UNCHECKED, true), button)

        assertEquals(
            "Expected push button \"Save\" in $APP_LABEL to be unchecked, but it is not unchecked",
            describeCheckFailed(APP_LABEL, error),
        )
    }

    @Test
    fun `says an element is still there when it was expected gone`() {
        val error = AgentError.CheckFailed(ElementCheck.Gone, button)

        assertEquals(
            "Expected push button \"Save\" in $APP_LABEL to be gone, but it is still there",
            describeCheckFailed(APP_LABEL, error),
        )
    }
}
