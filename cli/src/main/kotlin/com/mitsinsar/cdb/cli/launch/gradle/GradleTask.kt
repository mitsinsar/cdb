package com.mitsinsar.cdb.cli.launch.gradle

private const val PATH_SEPARATOR = ':'
private const val ROOT_PROJECT_PATH = ":"
private const val TASK_LIST_SEPARATOR = ','

internal data class GradleTask(
    val projectPath: String?,
    val name: String,
)

internal sealed interface GradleTaskParse {
    data class Parsed(
        val task: GradleTask,
    ) : GradleTaskParse

    data class Invalid(
        val problem: String,
    ) : GradleTaskParse
}

internal fun parseGradleTask(text: String): GradleTaskParse {
    val isBlankOrSpaced = text.isEmpty() || text.any(Char::isWhitespace)
    if (isBlankOrSpaced) return GradleTaskParse.Invalid(GradleLaunchText.notOneTask(text))
    if (TASK_LIST_SEPARATOR in text) return GradleTaskParse.Invalid(GradleLaunchText.taskList(text))
    if (PATH_SEPARATOR !in text) return GradleTaskParse.Parsed(GradleTask(projectPath = null, name = text))
    return parseTaskPathText(text)
}

private fun parseTaskPathText(text: String): GradleTaskParse {
    if (text.endsWith(PATH_SEPARATOR)) return GradleTaskParse.Invalid(GradleLaunchText.notOneTask(text))
    if (!text.startsWith(PATH_SEPARATOR)) return GradleTaskParse.Invalid(GradleLaunchText.relativeTaskPath(text))
    return parseTaskPath(text)
}

private fun parseTaskPath(text: String): GradleTaskParse {
    val segments = text.removePrefix(ROOT_PROJECT_PATH).split(PATH_SEPARATOR)
    if (segments.any(String::isEmpty)) return GradleTaskParse.Invalid(GradleLaunchText.notOneTask(text))
    val projectPath = ROOT_PROJECT_PATH + segments.dropLast(1).joinToString(ROOT_PROJECT_PATH)
    return GradleTaskParse.Parsed(GradleTask(projectPath, segments.last()))
}
