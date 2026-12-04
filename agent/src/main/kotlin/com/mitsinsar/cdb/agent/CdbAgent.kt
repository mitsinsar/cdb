package com.mitsinsar.cdb.agent

import java.lang.instrument.Instrumentation

object CdbAgent {
    @JvmStatic
    fun premain(
        ignored: String?,
        instrumentation: Instrumentation,
    ) = AgentStarter.start(AgentConfig::fromSystemProperties, instrumentation)

    @JvmStatic
    fun agentmain(
        arguments: String?,
        instrumentation: Instrumentation,
    ) = AgentStarter.start({ AgentConfig.fromAgentArguments(arguments) }, instrumentation)
}
