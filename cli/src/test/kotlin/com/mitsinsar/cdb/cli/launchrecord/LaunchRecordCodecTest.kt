package com.mitsinsar.cdb.cli.launchrecord

import com.mitsinsar.cdb.protocol.DecodeResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LaunchRecordCodecTest {
    private fun assertRoundTrips(record: LaunchRecord) {
        val decoded = LaunchRecordCodec.decode(LaunchRecordCodec.encode(record))

        assertEquals(DecodeResult.Decoded(record), decoded)
    }

    @Test
    fun `rejects a launch id that is a path`() {
        val decoded = LaunchRecordCodec.decode(LaunchRecordCodec.encode(sampleRecord(launchId = "../../outside")))

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }

    @Test
    fun `round trips a record with every field`() {
        val everything =
            RecordedArguments(
                jar = "build/app.jar",
                classpath = "lib/*",
                main = "app.Main",
                args = listOf("--fast", "x y"),
                java = "/jdk/bin/java",
                command = listOf("./start.sh", "-v"),
                jvmArgs = listOf("-Xmx1g"),
                envKeys = listOf("API_URL"),
                unsetEnv = listOf("DEBUG"),
                cwd = "work",
                givenName = "Mine",
                dataDir = "data",
                agent = "agent.jar",
                inject = "env",
                until = "agent",
                log = "app.log",
                locale = null,
                timeZone = null,
                scale = null,
                gradle = false,
                task = null,
                gradleArgs = emptyList(),
                bundle = null,
                ownRuntime = false,
                copy = false,
            )

        assertRoundTrips(sampleRecord().copy(launch = everything))
    }

    @Test
    fun `round trips a record with only the required fields`() {
        assertRoundTrips(sampleRecord().copy(logFile = null))
    }

    @Test
    fun `round trips a record with the environment`() {
        val environment = sampleArguments().copy(locale = "de-DE", timeZone = "Asia/Tokyo", scale = "3")

        assertRoundTrips(sampleRecord().copy(launch = environment))
    }

    @Test
    fun `reads a record without the environment fields`() {
        val sliceSevenText =
            """{"version":1,"launchId":"launch-1","name":"SampleAppKt","pid":4812,""" +
                """"startedAt":"2026-12-01T10:42:00Z","workingDirectory":"/home/me/app",""" +
                """"logFile":"/home/me/.cdb/logs/launch-1.log","jar":"build/app.jar","classpath":null,""" +
                """"main":null,"args":[],"java":null,"command":[],"jvmArgs":[],"envKeys":[],"unsetEnv":[],""" +
                """"cwd":null,"givenName":null,"dataDir":null,"agent":null,"inject":null,"until":"window","log":null}"""

        val decoded = LaunchRecordCodec.decode(sliceSevenText)

        assertEquals(DecodeResult.Decoded(sampleRecord()), decoded)
    }

    @Test
    fun `round trips a gradle launch`() {
        val gradle = sampleArguments(jar = null).copy(gradle = true, task = "hotRun", gradleArgs = listOf("--offline"))

        assertRoundTrips(sampleRecord().copy(launch = gradle))
    }

    @Test
    fun `reads a record written before gradle launches existed`() {
        val text = LaunchRecordCodec.encode(sampleRecord())
        val old = text.replace(",\"gradle\":false,\"task\":null,\"gradleArgs\":[]", "")

        val decoded = LaunchRecordCodec.decode(old)

        assertTrue(old != text && !old.contains("gradle"), old)
        assertEquals(DecodeResult.Decoded(sampleRecord()), decoded)
    }

    @Test
    fun `round-trips a bundle launch through the record`() {
        val bundle = sampleArguments(jar = null).copy(bundle = "/apps/My App.app", ownRuntime = true, copy = true)

        assertRoundTrips(sampleRecord().copy(launch = bundle))
    }

    @Test
    fun `reads a record written before bundle launches existed`() {
        val text = LaunchRecordCodec.encode(sampleRecord())
        val old = text.replace(",\"bundle\":null,\"ownRuntime\":false,\"copy\":false", "")

        val decoded = LaunchRecordCodec.decode(old)

        assertTrue(old != text && !old.contains("bundle"), old)
        assertEquals(DecodeResult.Decoded(sampleRecord()), decoded)
    }

    @Test
    fun `rejects a record of another version`() {
        val text = LaunchRecordCodec.encode(sampleRecord()).replace("\"version\":1", "\"version\":2")

        val decoded = LaunchRecordCodec.decode(text)

        assertTrue(decoded is DecodeResult.Rejected && decoded.reason.contains("version"), "Decoded: $decoded")
    }

    @Test
    fun `reports a newer version before looking at other fields`() {
        val text = """{"version":2,"somethingNew":true}"""

        val decoded = LaunchRecordCodec.decode(text)

        assertTrue(decoded is DecodeResult.Rejected && decoded.reason.contains("version is 2"), "Decoded: $decoded")
    }

    @Test
    fun `rejects a record with a missing field naming it`() {
        val text = LaunchRecordCodec.encode(sampleRecord()).replace("\"pid\"", "\"pidx\"")

        val decoded = LaunchRecordCodec.decode(text)

        assertTrue(decoded is DecodeResult.Rejected && decoded.reason.contains("pid"), "Decoded: $decoded")
    }

    @Test
    fun `never writes an environment value`() {
        val record = sampleRecord().copy(launch = sampleArguments(envKeys = listOf("TOKEN")))

        val text = LaunchRecordCodec.encode(record)

        assertEquals(1, Regex("\"TOKEN\"").findAll(text).count())
        assertTrue(text.contains("\"envKeys\":[\"TOKEN\"]"))
    }
}
