package com.mitsinsar.cdb.agent.dialog

import java.io.File

internal data class PathReading(
    val path: String,
    val exists: Boolean,
    val isParentFolder: Boolean,
)

internal fun readPaths(
    paths: List<String>,
    facts: PathFacts,
): List<PathReading> = paths.map { path -> readPath(path, facts) }

private fun readPath(
    path: String,
    facts: PathFacts,
): PathReading {
    val file = File(path)
    if (!file.isAbsolute) return PathReading(path, exists = false, isParentFolder = false)
    val parent = file.parent
    return PathReading(path, facts.exists(path), parent == null || facts.isFolder(parent))
}
