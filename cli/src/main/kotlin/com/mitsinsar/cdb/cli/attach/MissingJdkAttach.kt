package com.mitsinsar.cdb.cli.attach

internal object MissingJdkAttach : JvmAttach {
    override fun listJvms(): JvmListing = JvmListing.AttachUnavailable

    override fun loadAgent(load: AgentLoad): LoadOutcome = LoadOutcome.AttachUnavailable
}
