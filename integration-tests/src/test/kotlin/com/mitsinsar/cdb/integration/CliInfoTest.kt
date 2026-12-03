package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import kotlin.time.measureTimedValue

private const val EVENT_THREAD_NAME_PREFIX = "AWT-EventQueue-"
private val versionPattern = Regex("""\d+(\.\d+)+""")
private val infoLabels = listOf("App", "Uptime", "Java", "System", "Compose", "Heap", "Non-heap", "Threads", "CPU")

class CliInfoTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports the sample's java and compose versions as json`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val info = parseObject(runInfo(sample, cdbHome, listOf("info", "--json")).stdout.trim())

        assertEquals(System.getProperty("java.version"), textAt(info, "java", "version"))
        assertEquals(sample.composeVersion, textAt(info, "compose", "version"))
        val skikoVersion = textAt(info, "compose", "skikoVersion")
        assertTrue(versionPattern.matches(skikoVersion), "Skiko version: $skikoVersion")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports memory threads and cpu as json`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val info = parseObject(runInfo(sample, cdbHome, listOf("info", "--json")).stdout.trim())

        val heap = objectAt(objectAt(info, "memory"), "heap")
        assertTrue(numberAt(heap, "usedBytes") in 1.0..numberAt(heap, "committedBytes"), "Heap: $heap")
        assertTrue(numberAt(objectAt(info, "threads"), "live") >= 1, "Threads: ${info.fields["threads"]}")
        assertTrue(numberAt(objectAt(info, "cpu"), "recentPercent") >= 0, "CPU: ${info.fields["cpu"]}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the event thread first in the thread dump`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val arguments = listOf("info", "--threads", "--json")
        val (result, duration) = withReadySample(sample, cdbHome) { measureTimedValue { runCli(cdbHome, arguments) } }
        println("cdb info --threads --json on $sample took $duration")
        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")

        val firstThread = (parseObject(result.stdout.trim()).fields["threadDump"] as JsonArray).items.first()
        val eventThread = firstThread as JsonObject
        assertEquals(JsonBoolean(true), eventThread.fields["isEventThread"], "First thread: $eventThread")
        val name = (eventThread.fields["name"] as JsonString).value
        assertTrue(name.startsWith(EVENT_THREAD_NAME_PREFIX), "First thread: $name")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `prints every label in order`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = runInfo(sample, cdbHome, listOf("info"))

        val lines = result.stdout.lines().filter(String::isNotBlank)
        val firstWords = lines.map { line -> line.substringBefore(" ") }
        assertEquals(infoLabels, firstWords, "Stdout:\n${result.stdout}")
    }

    private fun runInfo(
        sample: SampleAppBuild,
        cdbHome: Path,
        arguments: List<String>,
    ): CliktCommandTestResult {
        val result = withReadySample(sample, cdbHome) { runCli(cdbHome, arguments) }
        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        return result
    }

    private fun <T> withReadySample(
        sample: SampleAppBuild,
        cdbHome: Path,
        action: () -> T,
    ): T =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()
            action()
        }

    private fun objectAt(
        json: JsonObject,
        field: String,
    ): JsonObject = json.fields[field] as JsonObject

    private fun textAt(
        json: JsonObject,
        group: String,
        field: String,
    ): String = (objectAt(json, group).fields[field] as JsonString).value

    private fun numberAt(
        json: JsonObject,
        field: String,
    ): Double = (json.fields[field] as JsonNumber).value
}
