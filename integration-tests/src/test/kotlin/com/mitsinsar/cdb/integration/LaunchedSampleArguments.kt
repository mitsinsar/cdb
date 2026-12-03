package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import java.nio.file.Path

private val javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString()

fun launchSampleArguments(sample: SampleAppBuild): List<String> {
    val jvmArgumentFlags = hiddenSampleJvmArguments.flatMap { argument -> listOf("--jvm-arg", argument) }
    val agentJar = System.getProperty("cdb.agentJar")
    val target = listOf("--java", javaExecutable) + jvmArgumentFlags + listOf("--jar", sample.appJar.toString())
    return listOf("launch", "--agent", agentJar, "--json") + target
}

fun launchSample(
    cdbHome: Path,
    sample: SampleAppBuild,
): LaunchedSample {
    val result = runCli(cdbHome, launchSampleArguments(sample))
    check(result.statusCode == 0) { "launch failed: ${result.stderr}" }
    return launchedSampleOf(result)
}

data class LaunchedSample(
    val name: String,
    val pid: Long,
    val launchId: String,
)

fun launchedSampleOf(result: CliktCommandTestResult): LaunchedSample {
    val json = parseObject(result.stdout.trim())
    return LaunchedSample(textOf(json, "name"), numberOf(json, "pid"), textOf(json, "launchId"))
}

fun numberOf(
    json: JsonObject,
    field: String,
): Long = (json.fields[field] as JsonNumber).value.toLong()

private fun textOf(
    json: JsonObject,
    field: String,
): String = (json.fields[field] as JsonString).value
