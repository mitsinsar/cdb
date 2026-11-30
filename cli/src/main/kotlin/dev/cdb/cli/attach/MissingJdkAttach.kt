package dev.cdb.cli.attach

internal object MissingJdkAttach : JvmAttach {
    override fun listJvms(): List<AttachableJvm> = emptyList()

    override fun loadAgent(load: AgentLoad): LoadOutcome = LoadOutcome.AttachUnavailable
}
