package com.mitsinsar.cdb.cli.launch

private val PACKAGED_SUFFIXES = listOf(".app", ".exe", ".msi")
private const val MAC_APP_LAUNCHER_FOLDER = ".app/Contents/MacOS/"

internal fun packagedAppProblem(target: LaunchTarget): String? {
    val path = packagedCandidate(target) ?: return null
    return if (isPackagedPath(path)) LaunchText.packagedApp(path) else null
}

private fun packagedCandidate(target: LaunchTarget): String? =
    when (target) {
        is LaunchTarget.Jar -> target.path.toString()
        is LaunchTarget.MainClass, is LaunchTarget.Gradle -> null
        is LaunchTarget.Command -> target.words.firstOrNull()?.takeUnless(::isJavaExecutable)
    }

private fun isPackagedPath(path: String): Boolean {
    val trimmed = path.trimEnd('/', '\\')
    return PACKAGED_SUFFIXES.any { suffix -> trimmed.endsWith(suffix, ignoreCase = true) } ||
        path.contains(MAC_APP_LAUNCHER_FOLDER, ignoreCase = true)
}
