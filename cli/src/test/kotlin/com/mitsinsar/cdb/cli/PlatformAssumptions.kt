package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.discovery.POSIX_ATTRIBUTE_VIEW
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.nio.file.FileSystems
import java.nio.file.Path

private const val PATH_WITH_DOUBLE_QUOTE = "a\"b"

internal fun assumePosixFileSystem() {
    assumeTrue(
        POSIX_ATTRIBUTE_VIEW in FileSystems.getDefault().supportedFileAttributeViews(),
        "File permissions and executable scripts exist only on POSIX file systems",
    )
}

internal fun assumePathsCanHoldDoubleQuotes() {
    val canHoldDoubleQuote = runCatching { Path.of(PATH_WITH_DOUBLE_QUOTE) }.isSuccess
    assumeTrue(canHoldDoubleQuote, "This file system allows no double quote in a path")
}
