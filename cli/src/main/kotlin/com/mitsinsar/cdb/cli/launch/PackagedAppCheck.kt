package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.BundleLookup
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.findAppBundle
import java.nio.file.Path

private val INSTALLER_SUFFIXES = listOf(".dmg", ".pkg", ".msi", ".deb", ".rpm")
private const val EXE_SUFFIX = ".exe"

internal fun packagedAppProblem(target: LaunchTarget): String? {
    val path = packagedCandidate(target) ?: return null
    return if (isInstaller(path)) BundleText.installer(path) else null
}

private fun packagedCandidate(target: LaunchTarget): String? =
    when (target) {
        is LaunchTarget.Jar -> target.path.toString()
        is LaunchTarget.MainClass, is LaunchTarget.Gradle -> null
        is LaunchTarget.Command -> target.words.firstOrNull()?.takeUnless(::isJavaExecutable)
    }

private fun isInstaller(path: String): Boolean {
    val trimmed = path.trimEnd('/', '\\')
    if (INSTALLER_SUFFIXES.any { suffix -> trimmed.endsWith(suffix, ignoreCase = true) }) return true
    return trimmed.endsWith(EXE_SUFFIX, ignoreCase = true) && !isInsideBundle(trimmed)
}

private fun isInsideBundle(path: String): Boolean = findAppBundle(Path.of(path)) !is BundleLookup.NotABundle
