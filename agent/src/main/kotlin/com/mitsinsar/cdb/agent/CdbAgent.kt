package com.mitsinsar.cdb.agent

object CdbAgent {
    @JvmStatic
    fun premain(ignored: String?) = AgentStarter.start(AgentConfig::fromSystemProperties)

    @JvmStatic
    fun agentmain(arguments: String?) = AgentStarter.start { AgentConfig.fromAgentArguments(arguments) }
}
