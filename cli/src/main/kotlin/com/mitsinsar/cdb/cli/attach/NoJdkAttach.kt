package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode

private const val JAVA_HOME_PROPERTY = "java.home"

internal fun noJdkAttachFailure(): CommandFailure =
    CommandFailure(ExitCode.NO_APP, AttachOutcomeText.noJdkAttach(System.getProperty(JAVA_HOME_PROPERTY)))
