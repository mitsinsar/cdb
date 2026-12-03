package com.mitsinsar.cdb.cli.attach

internal class FakeJvmAttach(
    private val jvms: List<AttachableJvm> = emptyList(),
    private val onLoad: (AgentLoad) -> LoadOutcome = { LoadOutcome.Loaded },
) : JvmAttach {
    val loads: MutableList<AgentLoad> = mutableListOf()

    override fun listJvms(): JvmListing = JvmListing.Listed(jvms)

    override fun loadAgent(load: AgentLoad): LoadOutcome {
        loads += load
        return onLoad(load)
    }
}
