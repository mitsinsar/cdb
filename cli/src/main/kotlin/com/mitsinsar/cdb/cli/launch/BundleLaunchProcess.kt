package com.mitsinsar.cdb.cli.launch

import java.io.File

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
