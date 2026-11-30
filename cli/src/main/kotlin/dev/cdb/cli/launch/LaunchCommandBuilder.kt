package dev.cdb.cli.launch

import dev.cdb.protocol.discovery.AgentProperties

internal const val JAVA_OPTIONS_VARIABLE = "JDK_JAVA_OPTIONS"

internal fun buildProcess(spec: LaunchSpec): BuiltProcess {
    val options = spec.options
    val agentOptions = agentOptionsOf(options)
    val environment = environmentChanges(options)
    return when (val target = spec.target) {
        is LaunchTarget.Jar -> BuiltProcess(jarCommand(target, options, agentOptions), environment)
        is LaunchTarget.MainClass -> BuiltProcess(mainClassCommand(target, options, agentOptions), environment)
        is LaunchTarget.Command -> buildCommandProcess(target, options, agentOptions)
    }
}

private fun agentOptionsOf(options: LaunchOptions): List<String> =
    listOfNotNull(
        "-javaagent:${options.agentJar}",
        "-D${AgentProperties.LAUNCH_ID}=${options.launchId}",
        "-D${AgentProperties.HOME}=${options.cdbHome}",
        options.name?.let { name -> "-D${AgentProperties.NAME}=$name" },
        options.dataDir?.let { dataDir -> "-D${AgentProperties.DATA_DIR}=$dataDir" },
    )

private fun jarCommand(
    target: LaunchTarget.Jar,
    options: LaunchOptions,
    agentOptions: List<String>,
): List<String> = jvmWords(options, agentOptions) + listOf("-jar", target.path.toString()) + target.args

private fun jvmWords(
    options: LaunchOptions,
    agentOptions: List<String>,
): List<String> = listOf(options.java) + options.jvmArgs + agentOptions

private fun mainClassCommand(
    target: LaunchTarget.MainClass,
    options: LaunchOptions,
    agentOptions: List<String>,
): List<String> = jvmWords(options, agentOptions) + listOf("-cp", target.classpath, target.main) + target.args

private fun buildCommandProcess(
    target: LaunchTarget.Command,
    options: LaunchOptions,
    agentOptions: List<String>,
): BuiltProcess {
    val environment = environmentChanges(options)
    if (injectsJavaAgent(target, options)) {
        val words = target.words
        return BuiltProcess(words.take(1) + agentOptions + words.drop(1), environment)
    }
    val javaOptions = mergeJavaOptions(options.existingJavaOptions, agentOptions)
    return BuiltProcess(target.words, environment + (JAVA_OPTIONS_VARIABLE to javaOptions))
}

internal fun usesEnvInjection(spec: LaunchSpec): Boolean {
    val target = spec.target as? LaunchTarget.Command ?: return false
    return !injectsJavaAgent(target, spec.options)
}

private fun injectsJavaAgent(
    target: LaunchTarget.Command,
    options: LaunchOptions,
): Boolean =
    when (options.inject) {
        Inject.JAVAAGENT -> true
        Inject.ENV -> false
        null -> target.words.firstOrNull()?.let(::isJavaExecutable) == true
    }

private fun environmentChanges(options: LaunchOptions): Map<String, String?> =
    options.env + options.unsetEnv.associateWith { null }
