package dev.cdb.cli.attach

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.protocol.discovery.PortFile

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
