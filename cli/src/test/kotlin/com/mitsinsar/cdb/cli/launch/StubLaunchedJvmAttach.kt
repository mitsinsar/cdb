package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.AgentLoadAttempt
import com.mitsinsar.cdb.cli.launch.bundle.AgentRequest
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import com.mitsinsar.cdb.cli.launch.bundle.LaunchedJvmAttach

internal class StubLaunchedJvmAttach(
    private val listing: JvmPids,
) : LaunchedJvmAttach {
    override fun listJvmPids(): JvmPids = listing

    override fun loadAgent(
        pid: Long,
        request: AgentRequest,
        timeoutMs: Long,
    ): AgentLoadAttempt = AgentLoadAttempt.Loaded
}
