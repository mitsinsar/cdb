package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.agent.liveThreads
import com.mitsinsar.cdb.protocol.process.ComposeVersions

private const val COMPOSE_RESOURCE = "androidx/compose/ui/awt/ComposeWindow.class"
private const val COMPOSE_ARTIFACT = "ui-desktop"
private const val SKIKO_RESOURCE = "org/jetbrains/skiko/Version.class"
private const val SKIKO_ARTIFACT = "skiko-awt"

internal class ComposeVersionReader(
    private val loaders: () -> List<ClassLoader>,
) {
    fun read(): ComposeVersions {
        val searched = loaders()
        return ComposeVersions(
            compose = versionOf(searched, VersionedResource(COMPOSE_RESOURCE, COMPOSE_ARTIFACT)),
            skiko = versionOf(searched, VersionedResource(SKIKO_RESOURCE, SKIKO_ARTIFACT)),
        )
    }
}

internal fun systemClassLoaders(): List<ClassLoader> = classLoadersOf(liveThreads())

internal fun classLoadersOf(threads: Collection<Thread>): List<ClassLoader> {
    val contextLoaders = threads.mapNotNull { thread -> thread.contextClassLoader }
    return (listOf(ClassLoader.getSystemClassLoader()) + contextLoaders).distinct()
}

private data class VersionedResource(
    val path: String,
    val artifact: String,
)

private fun versionOf(
    loaders: List<ClassLoader>,
    resource: VersionedResource,
): String? {
    val location = loaders.firstNotNullOfOrNull { loader -> loader.getResource(resource.path) } ?: return null
    val fileName = jarFileNameOf(location) ?: return null
    return versionInJarName(resource.artifact, fileName)
}
