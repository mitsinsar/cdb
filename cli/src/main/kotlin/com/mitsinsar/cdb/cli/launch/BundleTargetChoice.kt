package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.AppBundle
import com.mitsinsar.cdb.cli.launch.bundle.BundleLookup
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.JavaSetting
import com.mitsinsar.cdb.cli.launch.bundle.findAppBundleAt
import com.mitsinsar.cdb.cli.launch.bundle.looksLikePackagedApp
import com.mitsinsar.cdb.cli.launch.bundle.pathOfWord
import java.nio.file.Files
import java.nio.file.Path

internal fun bundleLookupOf(
    command: List<String>,
    workingDirectory: Path,
): BundleLookup {
    val word = command.firstOrNull()?.takeUnless(::isJavaExecutable) ?: return BundleLookup.NotABundle
    val path = pathOfWord(word) ?: return BundleLookup.NotABundle
    return findAppBundleAt(workingDirectory.resolve(path).toString())
}

internal fun missingBundleChoice(
    command: List<String>,
    workingDirectory: Path,
): TargetChoice.Refused? {
    val word = command.firstOrNull()?.takeUnless(::isJavaExecutable) ?: return null
    if (!looksLikePackagedApp(word)) return null
    val path = pathOfWord(word) ?: return null
    if (Files.exists(workingDirectory.resolve(path))) return null
    return TargetChoice.Refused(BundleText.noApp(word))
}

internal fun isPackagedApp(
    word: String,
    workingDirectory: Path,
): Boolean = bundleLookupOf(listOf(word), workingDirectory) !is BundleLookup.NotABundle

internal fun bundleChoice(
    bundle: AppBundle,
    flags: TargetFlags,
    names: LaunchTargetNames,
): TargetChoice {
    val refusedFlag = givenNonBundleFlag(flags, names)
    if (refusedFlag != null) return TargetChoice.Invalid(BundleText.notWithBundle(refusedFlag))
    if (flags.command.size > 1) return TargetChoice.Invalid(BundleText.bundleAlone(names.command, names.args))
    return TargetChoice.BundleChosen(bundle, flags.args, javaSettingOf(names), names.ownRuntime)
}

private fun givenNonBundleFlag(
    flags: TargetFlags,
    names: LaunchTargetNames,
): String? =
    listOfNotNull(
        names.jar.takeIf { flags.jar != null },
        names.classpath.takeIf { flags.classpath != null },
        names.main.takeIf { flags.main != null },
        names.gradle.takeIf { flags.isGradle },
        names.task.takeIf { flags.task != null },
        names.gradleArgs.takeIf { flags.gradleArgs.isNotEmpty() },
    ).firstOrNull()

private fun javaSettingOf(names: LaunchTargetNames): JavaSetting =
    names.java?.let(JavaSetting::Flag) ?: JavaSetting.Environment(names.env)
