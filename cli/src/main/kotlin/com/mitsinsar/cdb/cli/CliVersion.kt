package com.mitsinsar.cdb.cli

private const val FALLBACK_CLI_VERSION = "dev"

internal fun cliVersion(): String = CdbCommand::class.java.`package`?.implementationVersion ?: FALLBACK_CLI_VERSION
