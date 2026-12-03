package com.mitsinsar.cdb.cli.launch.gradle

private const val PLUGIN_ID = "com.mitsinsar.cdb"
private const val PLUGIN_CLASS = "com.mitsinsar.cdb.gradle.CdbPlugin"
private const val EXTENSION_NAME = "cdb"
private const val SEPARATOR = ", "

internal fun gradleInitScriptText(settings: GradleInitSettings): String {
    val rootBuildOnly = listOf(prepareSection(), checkSection(settings.task.name)).joinToString("\n")
    return listOf(settingsSection(settings), "if (gradle.parent == null) {", rootBuildOnly, "}").joinToString("\n") +
        "\n"
}

private fun settingsSection(settings: GradleInitSettings): String {
    val projectPath = settings.task.projectPath?.let(::groovyLiteral) ?: "null"
    return """
        initscript {
            dependencies { classpath files(${groovyLiteral(settings.pluginJar.toString())}) }
        }
        def cdbTaskName = ${groovyLiteral(settings.task.name)}
        def cdbProjectPath = $projectPath
        def cdbJvmArgs = ${groovyList(settings.launchJvmArgs)}
        def cdbAppArgs = ${groovyList(settings.appArgs)}
        def cdbEnvironment = ${groovyEnvironment(settings.environment)}
        def cdbPrepared = []
        """.trimIndent()
}

private fun prepareSection(): String {
    val pluginId = groovyLiteral(PLUGIN_ID)
    return """
        allprojects { project ->
            if (cdbProjectPath != null && project.path != cdbProjectPath) return
            def prepare = {
                def task = project.tasks.findByName(cdbTaskName)
                if (!(task instanceof JavaExec)) return
                cdbPrepared << project
                if (!project.plugins.hasPlugin($pluginId)) project.pluginManager.apply($PLUGIN_CLASS)
                task.jvmArgs(cdbJvmArgs)
                task.args(cdbAppArgs)
                cdbEnvironment.each { key, value ->
                    if (value == null) task.environment.remove(key) else task.environment(key, value)
                }
            }
            project.afterEvaluate { project.afterEvaluate { prepare() } }
        }
        """.trimIndent()
}

private fun checkSection(taskName: String): String {
    val noTask = groovyLiteral(GradleLaunchText.noJavaExecTask(taskName))
    val notListed = groovyLiteral(GradleLaunchText.pluginDoesNotListTask(taskName))
    val placeholder = groovyLiteral(GradleLaunchText.PROJECT_PLACEHOLDER)
    return """
        gradle.projectsEvaluated {
            if (cdbPrepared.isEmpty()) throw new GradleException($noTask)
            cdbPrepared.each { project ->
                def extension = project.extensions.findByName(${groovyLiteral(EXTENSION_NAME)})
                if (extension != null && !extension.taskNames.get().contains(cdbTaskName)) {
                    throw new GradleException($notListed.replace($placeholder, project.path))
                }
            }
        }
        """.trimIndent()
}

private fun groovyList(values: List<String>): String = values.joinToString(SEPARATOR, "[", "]") { groovyLiteral(it) }

private fun groovyEnvironment(environment: Map<String, String?>): String {
    if (environment.isEmpty()) return "[:]"
    return environment.entries.joinToString(SEPARATOR, "[", "]") { (key, value) ->
        "${groovyLiteral(key)}: ${value?.let(::groovyLiteral) ?: "null"}"
    }
}
