package com.mitsinsar.cdb.cli.stop

internal class TerminateOnlyProcess(
    private val process: FakeProcess,
) : ProcessHandle by process {
    override fun supportsNormalTermination(): Boolean = false

    override fun destroy(): Boolean = process.destroyForcibly()
}
