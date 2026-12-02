package dev.cdb.integration

import dev.cdb.cli.step.stepLabel
import java.nio.file.Files
import java.nio.file.Path

private const val JSON_FLAG = "--json"
private const val NAME_FLAG = "--name"
private const val SCRIPT_FILE_NAME = "flow.cdb"

data class SampleScript(
    val sample: SampleAppBuild,
    val appName: String,
    val steps: List<String>,
) {
    fun writeTo(folder: Path): Path = Files.write(folder.resolve(SCRIPT_FILE_NAME), listOf(launchLine()) + steps)

    private fun launchLine(): String {
        val launchWords = launchSampleArguments(sample).filter { word -> word != JSON_FLAG }
        return stepLabel(launchWords + listOf(NAME_FLAG, appName))
    }
}

fun scriptLine(vararg words: String): String = stepLabel(words.toList())
