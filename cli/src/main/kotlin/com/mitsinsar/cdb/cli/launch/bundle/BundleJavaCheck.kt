package com.mitsinsar.cdb.cli.launch.bundle

internal data class BundleJavaVersions(
    val appName: String,
    val appMajor: Int?,
    val java: String,
    val jdkMajor: Int?,
)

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
    javaFlag: String,
): BundleJavaCheck {
    val appMajor = versions.appMajor ?: return BundleJavaCheck.Unchecked(BundleText.unknownAppJava(versions.appName))
    val jdkMajor =
        versions.jdkMajor
            ?: return BundleJavaCheck.Unchecked(BundleText.unknownJdkJava(versions.java, versions.appName, appMajor))
    if (appMajor <= jdkMajor) return BundleJavaCheck.Fits
    return BundleJavaCheck.TooOld(BundleText.jdkTooOld(versions, javaFlag))
}
