package com.mitsinsar.cdb.cli.selector

import com.mitsinsar.cdb.protocol.request.REGEX_MAX_PATTERN_LENGTH
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SelectorRulesTest {
    private val names = SelectorNames("a text", "--tag", "--contains", "--index", "--role", "--regex")
    private val intoNames = SelectorNames("--into", "--into-tag", "--contains", "--index", "--role", "--regex")
    private val plain = ElementSelector(null, isSubstringMatch = false, isRegex = false, null, null, null)

    @Test
    fun `refuses contains when no text is given`() {
        val problem = selectorProblem(plain.copy(tag = "save", isSubstringMatch = true), names)

        assertEquals("--contains matches a text, so it needs one.", problem)
    }

    @Test
    fun `refuses regex when no text is given`() {
        val problem = selectorProblem(plain.copy(role = "button", isRegex = true), names)

        assertEquals("--regex reads a text as a pattern, so it needs one.", problem)
    }

    @Test
    fun `names the text flag when contains is given without it`() {
        val problem = selectorProblem(plain.copy(tag = "search", isSubstringMatch = true), intoNames)

        assertEquals("--contains matches the text of --into, so it needs --into.", problem)
    }

    @Test
    fun `names the text flag when regex is given without it`() {
        val problem = selectorProblem(plain.copy(role = "text", isRegex = true), intoNames)

        assertEquals("--regex reads the text of --into as a pattern, so it needs --into.", problem)
    }

    @Test
    fun `refuses contains and regex together`() {
        val problem = selectorProblem(plain.copy(text = "Save", isSubstringMatch = true, isRegex = true), names)

        assertEquals("Give at most one of --contains and --regex.", problem)
    }

    @Test
    fun `refuses a pattern that does not compile with its reason`() {
        val problem = selectorProblem(plain.copy(text = "(", isRegex = true), names)

        assertEquals("--regex needs a valid pattern, but the pattern \"(\" does not compile: Unclosed group.", problem)
    }

    @Test
    fun `refuses a pattern longer than the longest allowed`() {
        val tooLong = "a".repeat(REGEX_MAX_PATTERN_LENGTH + 1)

        val problem = selectorProblem(plain.copy(text = tooLong, isRegex = true), names)

        val expected =
            "--regex needs a valid pattern, but the pattern is longer than $REGEX_MAX_PATTERN_LENGTH characters."
        assertEquals(expected, problem)
    }

    @Test
    fun `accepts a role and a pattern that compiles`() {
        val problem = selectorProblem(plain.copy(text = "^Save", isRegex = true, role = "button"), names)

        assertNull(problem)
    }
}
