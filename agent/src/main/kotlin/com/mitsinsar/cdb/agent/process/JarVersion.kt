package com.mitsinsar.cdb.agent.process

import java.net.URL

private const val JAR_PROTOCOL = "jar"
private const val FILE_URL_PREFIX = "file:"
private const val JAR_ENTRY_SEPARATOR = "!/"
private const val PATH_SEPARATOR = '/'
private val VERSION_IN_JAR_NAME = Regex("""(\d+(?:\.\d+)+(?:-(?:alpha|beta|rc|dev)[0-9A-Za-z.]*)?)(?:-.*)?\.jar""")

internal fun jarFileNameOf(resource: URL): String? {
    if (resource.protocol != JAR_PROTOCOL) return null
    val jarUrl = resource.path.substringBefore(JAR_ENTRY_SEPARATOR)
    if (!jarUrl.startsWith(FILE_URL_PREFIX)) return null
    return percentDecoded(jarUrl.substringAfterLast(PATH_SEPARATOR))
}

internal fun versionInJarName(
    artifact: String,
    fileName: String,
): String? {
    val prefix = "$artifact-"
    if (!fileName.startsWith(prefix)) return null
    return VERSION_IN_JAR_NAME.matchEntire(fileName.removePrefix(prefix))?.groupValues?.get(1)
}
