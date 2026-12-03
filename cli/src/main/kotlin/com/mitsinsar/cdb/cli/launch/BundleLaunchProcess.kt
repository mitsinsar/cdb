package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.AgentRequest
import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentArgumentsCodec
import java.io.File

internal fun bundleCommand(
    target: LaunchTarget.Bundle,
    options: LaunchOptions,
): List<String> =
    when (target.mode) {
        BundleMode.JDK -> bundleJdkCommand(target, options)
        BundleMode.OWN_RUNTIME -> listOf(target.bundle.launcher.toString()) + target.appArgs
    }

internal fun bundleJdkCommand(
    target: LaunchTarget.Bundle,
    options: LaunchOptions,
): List<String> {
    val config = target.config
    val classpath = config.classpath.joinToString(File.pathSeparator)
    val mainClass = LaunchTarget.MainClass(classpath, config.mainClass, config.arguments + target.appArgs)
    val javaOptions = config.javaOptions + javaAgentOptionsOf(options) + launchPropertiesOf(options) + options.jvmArgs
    return mainClassCommand(mainClass, options, javaOptions)
}

internal fun ownRuntimeAgentOf(spec: LaunchSpec): AgentRequest? {
    val target = spec.target as? LaunchTarget.Bundle ?: return null
    if (target.mode != BundleMode.OWN_RUNTIME) return null
    val options = spec.options
    val agentJar = options.agentJar ?: return null
    val arguments = AgentArguments(options.cdbHome.toString(), options.name, options.launchId)
    return AgentRequest(agentJar, AgentArgumentsCodec.encode(arguments), options.name ?: target.bundle.name)
}
