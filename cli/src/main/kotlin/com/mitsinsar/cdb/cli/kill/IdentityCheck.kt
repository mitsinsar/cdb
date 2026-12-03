package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.stop.VerifiedApp
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response

internal sealed interface CheckedApp {
    data class Verified(
        val app: VerifiedApp,
    ) : CheckedApp

    data class Stale(
        val portFile: PortFile,
    ) : CheckedApp

    data class Gone(
        val portFile: PortFile,
    ) : CheckedApp

    data class Unverifiable(
        val portFile: PortFile,
    ) : CheckedApp
}

internal class IdentityCheck(
    private val findProcess: (Long) -> ProcessHandle?,
    private val askInfo: (PortFile) -> ClientResult,
) {
    fun check(portFile: PortFile): CheckedApp {
        val process = findProcess(portFile.pid) ?: return CheckedApp.Gone(portFile)
        val processStart = process.info().startInstant().orElse(null)
        return when (verifyIdentity(portFile, processStart) { isProvenByAgent(portFile) }) {
            Identity.Verified -> CheckedApp.Verified(VerifiedApp(portFile, process))
            Identity.NotTheApp -> CheckedApp.Stale(portFile)
            Identity.Unverifiable -> CheckedApp.Unverifiable(portFile)
        }
    }

    private fun isProvenByAgent(portFile: PortFile): Boolean {
        val answer = askInfo(portFile) as? ClientResult.Answered ?: return false
        val success = answer.outcome as? Response.Outcome.Success ?: return false
        return success.result is CommandResult.InfoResult
    }
}
