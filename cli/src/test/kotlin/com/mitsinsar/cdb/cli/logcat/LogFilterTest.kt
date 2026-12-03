package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.request.REGEX_MAX_READS_PER_LOOKUP
import com.mitsinsar.cdb.protocol.response.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val LINES_OVER_BUDGET = 1_000

class LogFilterTest {
    private val everything = LogQuery(LogLevel.TRACE, grep = null, isRegex = false, isUncaughtOnly = false)

    @Test
    fun `keeps lines at or above the level`() {
        val debug = sampleLine("loading", LogLevel.DEBUG)
        val warn = sampleLine("slow", LogLevel.WARN)
        val error = sampleLine("failed", LogLevel.ERROR)

        val outcome = LogFilter(everything.copy(minimumLevel = LogLevel.WARN)).filter(listOf(debug, warn, error))

        assertEquals(FilterOutcome.Passed(listOf(warn, error)), outcome)
    }

    @Test
    fun `keeps lines containing the text`() {
        val ready = sampleLine("cdb-sample: ready")
        val tick = sampleLine("cdb-sample: tick 1")

        val outcome = LogFilter(everything.copy(grep = "ready")).filter(listOf(ready, tick))

        assertEquals(FilterOutcome.Passed(listOf(ready)), outcome)
    }

    @Test
    fun `matches a regular expression`() {
        val first = sampleLine("tick 1")
        val twelfth = sampleLine("tick 12")

        val outcome = LogFilter(everything.copy(grep = "^tick \\d$", isRegex = true)).filter(listOf(first, twelfth))

        assertEquals(FilterOutcome.Passed(listOf(first)), outcome)
    }

    @Test
    fun `matches the logger and stack trace of a structured line`() {
        val logged = sampleLine("cache miss", source = LineSource.JUL).copy(logger = "com.example.Repository")
        val thrown = sampleLine("boom", source = LineSource.UNCAUGHT).copy(stackTrace = "\tat com.example.Screen")
        val other = sampleLine("unrelated")

        val outcome = LogFilter(everything.copy(grep = "com.example")).filter(listOf(logged, thrown, other))

        assertEquals(FilterOutcome.Passed(listOf(logged, thrown)), outcome)
    }

    @Test
    fun `keeps only uncaught lines`() {
        val thrown = sampleLine("Exception in thread \"main\"", LogLevel.ERROR).copy(isUncaught = true)
        val logged = sampleLine("failed", LogLevel.ERROR)

        val outcome = LogFilter(everything.copy(isUncaughtOnly = true)).filter(listOf(thrown, logged))

        assertEquals(FilterOutcome.Passed(listOf(thrown)), outcome)
    }

    @Test
    fun `shows a continuation with its head`() {
        val head = sampleLine("Exception in thread \"main\" boom", LogLevel.ERROR)
        val frame = sampleLine("\tat com.example.Main", LogLevel.ERROR).continuing()

        val outcome = LogFilter(everything.copy(grep = "boom")).filter(listOf(head, frame))

        assertEquals(FilterOutcome.Passed(listOf(head, frame)), outcome)
    }

    @Test
    fun `hides a continuation whose head was hidden`() {
        val head = sampleLine("Exception in thread \"main\" boom", LogLevel.ERROR)
        val frame = sampleLine("\tat com.example.Main boom", LogLevel.ERROR).continuing()

        val outcome = LogFilter(everything.copy(grep = "Main")).filter(listOf(head, frame))

        assertEquals(FilterOutcome.Passed(emptyList<LogLine>()), outcome)
    }

    @Test
    fun `follows a head across batches`() {
        val filter = LogFilter(everything.copy(grep = "boom"))
        val head = sampleLine("boom", source = LineSource.STDERR)
        val otherStream = sampleLine("quiet", source = LineSource.STDOUT)
        val frame = sampleLine("\tat com.example.Main", source = LineSource.STDERR).continuing()

        filter.filter(listOf(head, otherStream))
        val outcome = filter.filter(listOf(frame))

        assertEquals(FilterOutcome.Passed(listOf(frame)), outcome)
    }

    @Test
    fun `reports a pattern over the budget`() {
        val pattern = "b"
        val line = sampleLine("a".repeat(REGEX_MAX_READS_PER_LOOKUP / LINES_OVER_BUDGET))

        val outcome =
            LogFilter(
                everything.copy(grep = pattern, isRegex = true),
            ).filter(List(LINES_OVER_BUDGET * 2) { line })

        assertEquals(FilterOutcome.TooExpensive(pattern), outcome)
    }

    @Test
    fun `keeps an unknown level at any level`() {
        val unknown = sampleLine("from a later agent", LogLevel.UNKNOWN)

        val outcome = LogFilter(everything.copy(minimumLevel = LogLevel.ERROR)).filter(listOf(unknown))

        assertEquals(FilterOutcome.Passed(listOf(unknown)), outcome)
    }
}
