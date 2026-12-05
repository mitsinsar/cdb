package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.selection.PendingDiagnosis

internal data class CommandFailure(
    val exitCode: ExitCode,
    val message: String,
    val diagnosis: PendingDiagnosis = PendingDiagnosis.NONE,
)
