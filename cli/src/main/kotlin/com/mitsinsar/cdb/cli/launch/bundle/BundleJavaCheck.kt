package com.mitsinsar.cdb.cli.launch.bundle

internal data class BundleJavaVersions(
    val appName: String,
    val appMajor: Int?,
    val java: String,
    val jdkMajor: Int?,
)

internal sealed interface JavaSetting {
    data class Flag(
        val name: String,
    ) : JavaSetting

    data class Environment(
        val parameter: String,
    ) : JavaSetting
}

internal sealed interface BundleJavaCheck {
    data object Fits : BundleJavaCheck

    data class Unchecked(
        val warning: String,
    ) : BundleJavaCheck

    data class TooOld(
        val problem: String,
    ) : BundleJavaCheck
}

internal fun checkBundleJava(
    versions: BundleJavaVersions,
    javaSetting: JavaSetting,
): BundleJavaCheck {
    val appMajor = versions.appMajor ?: return BundleJavaCheck.Unchecked(BundleText.unknownAppJava(versions.appName))
    val jdkMajor =
        versions.jdkMajor ?: return BundleJavaCheck.Unchecked(BundleText.unknownJdkJava(versions, javaSetting))
    if (appMajor <= jdkMajor) return BundleJavaCheck.Fits
    return BundleJavaCheck.TooOld(BundleText.jdkTooOld(versions, javaSetting))
}
