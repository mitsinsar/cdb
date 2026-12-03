package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.LineParts
import com.mitsinsar.cdb.cli.step.LineWords
import com.mitsinsar.cdb.cli.step.WordPart
import com.mitsinsar.cdb.cli.step.splitLineParts
import com.mitsinsar.cdb.cli.step.stepLabel
import java.io.IOException
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.readLines

internal data class ScriptStep(
    val line: Int,
    val words: List<String>,
    val label: String,
)

internal sealed interface ScriptRead {
    data class Read(
        val steps: List<ScriptStep>,
    ) : ScriptRead

    data class Unreadable(
        val reason: String,
    ) : ScriptRead

    data class Unsplittable(
        val line: Int,
        val split: LineWords.Unsplittable,
    ) : ScriptRead

    data class Missing(
        val line: Int,
        val name: String,
    ) : ScriptRead

    data object Empty : ScriptRead
}

internal fun readScript(
    fileName: String,
    values: ScriptValues,
): ScriptRead =
    try {
        splitScript(Path.of(fileName).readLines(Charsets.UTF_8), values)
    } catch (error: IOException) {
        ScriptRead.Unreadable(unreadableReason(error))
    } catch (error: InvalidPathException) {
        ScriptRead.Unreadable(error.reason)
    }

internal fun splitScript(
    lines: List<String>,
    values: ScriptValues,
): ScriptRead {
    val steps = mutableListOf<ScriptStep>()
    lines.forEachIndexed { index, text ->
        when (val read = readLine(index + 1, text, values)) {
            is LineRead.Step -> steps += read.step
            is LineRead.Refused -> return read.refusal
            LineRead.Blank -> Unit
        }
    }
    if (steps.isEmpty()) return ScriptRead.Empty
    return ScriptRead.Read(steps.toList())
}

private sealed interface LineRead {
    data class Step(
        val step: ScriptStep,
    ) : LineRead

    data class Refused(
        val refusal: ScriptRead,
    ) : LineRead

    data object Blank : LineRead
}

private fun readLine(
    line: Int,
    text: String,
    values: ScriptValues,
): LineRead =
    when (val split = splitLineParts(text)) {
        is LineWords.Unsplittable -> LineRead.Refused(ScriptRead.Unsplittable(line, split))
        is LineParts.Split -> expandedLine(line, split.words, values)
    }

private fun expandedLine(
    line: Int,
    parts: List<List<WordPart>>,
    values: ScriptValues,
): LineRead {
    if (parts.isEmpty()) return LineRead.Blank
    return when (val expansion = expandStep(parts, values)) {
        is StepExpansion.Missing -> LineRead.Refused(ScriptRead.Missing(line, expansion.name))
        is StepExpansion.Expanded -> LineRead.Step(ScriptStep(line, expansion.words, stepLabel(expansion.labelWords)))
    }
}
