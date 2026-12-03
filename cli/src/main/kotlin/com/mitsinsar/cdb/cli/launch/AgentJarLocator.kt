package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

private const val INSTALL_AGENT_FOLDER = "agent"
private const val BUNDLED_AGENT_NAME = "cdb-agent.jar"

internal fun locateBundledAgent(cliJar: Path): Path? =
    locateInstallFile(cliJar, INSTALL_AGENT_FOLDER, BUNDLED_AGENT_NAME)

internal fun agentPathProblem(agentJar: Path): String? {
    val path = agentJar.toString()
    return if (DOUBLE_QUOTE in path) LaunchText.agentPathHasQuote(path) else null
}
