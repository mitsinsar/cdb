package dev.cdb.cli.launch

import java.nio.file.Files
import java.nio.file.Path

private const val INSTALL_LIB_FOLDER = "lib"
private const val INSTALL_AGENT_FOLDER = "agent"
private const val BUNDLED_AGENT_NAME = "cdb-agent.jar"
private const val DOUBLE_QUOTE = '"'

internal fun locateBundledAgent(cliJar: Path): Path? {
    val libFolder = cliJar.parent ?: return null
    if (libFolder.fileName?.toString() != INSTALL_LIB_FOLDER) return null
    val installFolder = libFolder.parent ?: return null
    val agentJar = installFolder.resolve(INSTALL_AGENT_FOLDER).resolve(BUNDLED_AGENT_NAME)
    return agentJar.takeIf { path -> Files.isRegularFile(path) }
}

internal fun agentPathProblem(agentJar: Path): String? {
    val path = agentJar.toString()
    return if (DOUBLE_QUOTE in path) LaunchText.agentPathHasQuote(path) else null
}
