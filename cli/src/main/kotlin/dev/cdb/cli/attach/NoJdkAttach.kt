package dev.cdb.cli.attach

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode

private const val JAVA_HOME_PROPERTY = "java.home"

internal fun noJdkAttachFailure(): CommandFailure =
    CommandFailure(ExitCode.NO_APP, AttachOutcomeText.noJdkAttach(System.getProperty(JAVA_HOME_PROPERTY)))
