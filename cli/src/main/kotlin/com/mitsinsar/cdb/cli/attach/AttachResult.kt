package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal sealed interface AttachResult {
    data class Attached(
        val portFile: PortFile,
    ) : AttachResult

    data class AlreadyAttached(
        val portFile: PortFile,
    ) : AttachResult

    data class Failed(
        val failure: CommandFailure,
    ) : AttachResult
}

internal fun failedWith(
    code: ExitCode,
    message: String,
): AttachResult.Failed = AttachResult.Failed(CommandFailure(code, message))

internal fun timedOut(message: String): AttachResult.Failed = failedWith(ExitCode.CHECK_FAILED, message)
