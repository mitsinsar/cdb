package com.mitsinsar.cdb.cli.attach

private const val OLD_STYLE_PREFIX = "1."

internal fun javaVersionOf(specificationVersion: String?): Int? =
    specificationVersion?.removePrefix(OLD_STYLE_PREFIX)?.toIntOrNull()
