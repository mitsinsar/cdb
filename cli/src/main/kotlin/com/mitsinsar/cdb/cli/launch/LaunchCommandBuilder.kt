package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.jvmOptionsOf
import com.mitsinsar.cdb.protocol.discovery.AgentProperties

internal const val JAVA_OPTIONS_VARIABLE = "JDK_JAVA_OPTIONS"

internal fun buildProcess(spec: LaunchSpec): BuiltProcess {
    val options = spec.options
    val javaOptions = options.jvmArgs + javaAgentOptionsOf(options) + launchPropertiesOf(options)
    val environment = environmentChanges(options)
    return when (val target = spec.target) {
        is LaunchTarget.Jar -> BuiltProcess(jarCommand(target, options, javaOptions), environment)
        is LaunchTarget.MainClass -> BuiltProcess(mainClassCommand(target, options, javaOptions), environment)
        is LaunchTarget.Command -> buildCommandProcess(target, options, javaOptions)
        is LaunchTarget.Gradle -> BuiltProcess(gradleCommand(target, options), environment = emptyMap())
        is LaunchTarget.Bundle -> BuiltProcess(bundleJdkCommand(target, options), environment)
    }
}

internal fun javaAgentOptionsOf(options: LaunchOptions): List<String> =
    listOfNotNull(options.agentJar?.let { agentJar -> "-javaagent:$agentJar" })

internal fun launchPropertiesOf(options: LaunchOptions): List<String> =
    listOfNotNull(
        "-D${AgentProperties.LAUNCH_ID}=${options.launchId}",
        "-D${AgentProperties.HOME}=${options.cdbHome}",
        options.name?.let { name -> "-D${AgentProperties.NAME}=$name" },
        options.dataDir?.let { dataDir -> "-D${AgentProperties.DATA_DIR}=$dataDir" },
    ) + jvmOptionsOf(options.environment)

private fun jarCommand(
    target: LaunchTarget.Jar,
    options: LaunchOptions,
    javaOptions: List<String>,
): List<String> = jvmWords(options, javaOptions) + listOf("-jar", target.path.toString()) + target.args

private fun jvmWords(
    options: LaunchOptions,
    javaOptions: List<String>,
): List<String> = listOf(options.java) + javaOptions

internal fun mainClassCommand(
    target: LaunchTarget.MainClass,
    options: LaunchOptions,
    javaOptions: List<String>,
): List<String> = jvmWords(options, javaOptions) + listOf("-cp", target.classpath, target.main) + target.args

private fun buildCommandProcess(
    target: LaunchTarget.Command,
    options: LaunchOptions,
    javaOptions: List<String>,
): BuiltProcess {
    val environment = environmentChanges(options)
    if (injectsJavaAgent(target, options)) {
        val words = target.words
        return BuiltProcess(words.take(1) + javaOptions + words.drop(1), environment)
    }
    val javaOptions = mergeJavaOptions(options.existingJavaOptions, javaOptions)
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

internal fun environmentChanges(options: LaunchOptions): Map<String, String?> =
    options.env + options.unsetEnv.associateWith { null }
