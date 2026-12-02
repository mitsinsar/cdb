package dev.cdb.cli.script

import dev.cdb.cli.step.LineWords
import dev.cdb.cli.step.SplitProblem
import dev.cdb.cli.step.splitWords
import dev.cdb.cli.step.stepLabel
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
        val column: Int,
        val problem: SplitProblem,
    ) : ScriptRead

    data object Empty : ScriptRead
}

internal fun readScript(fileName: String): ScriptRead =
    try {
        splitScript(Path.of(fileName).readLines(Charsets.UTF_8))
    } catch (error: IOException) {
        ScriptRead.Unreadable(unreadableReason(error))
    } catch (error: InvalidPathException) {
        ScriptRead.Unreadable(error.reason)
    }

internal fun splitScript(lines: List<String>): ScriptRead {
    val steps = mutableListOf<ScriptStep>()
    lines.forEachIndexed { index, text ->
        when (val split = splitWords(text)) {
            is LineWords.Unsplittable -> return ScriptRead.Unsplittable(index + 1, split.column, split.problem)
            is LineWords.Split -> if (split.words.isNotEmpty()) steps += stepOf(index + 1, split.words)
        }
    }
    if (steps.isEmpty()) return ScriptRead.Empty
    return ScriptRead.Read(steps.toList())
}

private fun stepOf(
    line: Int,
    words: List<String>,
): ScriptStep = ScriptStep(line, words, stepLabel(words))
