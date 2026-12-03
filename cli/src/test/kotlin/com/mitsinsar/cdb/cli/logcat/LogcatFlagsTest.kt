package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LogcatFlagsTest {
    private val defaults =
        LogcatFlagValues(
            level = LogLevel.TRACE,
            grep = null,
            isRegex = false,
            isUncaughtOnly = false,
            tail = null,
            isFollowing = false,
            timeoutMs = null,
            isExpecting = false,
            isExpectingNone = false,
        )

    @Test
    fun `chooses everything by default`() {
        val query = LogQuery(LogLevel.TRACE, null, false, false)
        val expected = LogcatChoice.Chosen(query, tail = null, follow = null, expectation = LogExpectation.NONE)

        assertEquals(expected, chooseLogcat(defaults))
    }

    @Test
    fun `chooses a follow plan with its timeout`() {
        val choice = chooseLogcat(defaults.copy(isFollowing = true, timeoutMs = 2_000L)) as LogcatChoice.Chosen

        assertEquals(FollowPlan(2_000L), choice.follow)
    }

    @Test
    fun `chooses an expected line`() {
        val choice = chooseLogcat(defaults.copy(isExpecting = true)) as LogcatChoice.Chosen

        assertEquals(LogExpectation.SOME_LINE, choice.expectation)
    }

    @Test
    fun `chooses no expected line`() {
        val choice = chooseLogcat(defaults.copy(isExpectingNone = true)) as LogcatChoice.Chosen

        assertEquals(LogExpectation.NO_LINE, choice.expectation)
    }

    @Test
    fun `refuses expect and expect none together`() {
        val choice = chooseLogcat(defaults.copy(isExpecting = true, isExpectingNone = true))

        assertEquals(LogcatChoice.Invalid("--expect and --expect-none ask opposite things; pass one."), choice)
    }

    @Test
    fun `refuses regex without grep`() {
        assertEquals(LogcatChoice.Invalid(LogcatText.REGEX_NEEDS_GREP), chooseLogcat(defaults.copy(isRegex = true)))
    }

    @Test
    fun `refuses a pattern that does not compile`() {
        val choice = chooseLogcat(defaults.copy(grep = "(", isRegex = true)) as LogcatChoice.Invalid

        assertEquals(true, choice.problem.startsWith("--regex needs a valid pattern, but the pattern \"(\""))
    }

    @Test
    fun `refuses a timeout without follow`() {
        val choice = chooseLogcat(defaults.copy(timeoutMs = 2_000L))

        assertEquals(LogcatChoice.Invalid(LogcatText.TIMEOUT_NEEDS_FOLLOW), choice)
    }

    @Test
    fun `refuses a negative tail`() {
        val choice = chooseLogcat(defaults.copy(tail = -3))

        assertEquals(LogcatChoice.Invalid("--tail needs 0 or more lines, not -3."), choice)
    }
}
