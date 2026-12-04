package com.mitsinsar.cdb.agent.dialog

import java.io.File

internal interface PathFacts {
    fun exists(path: String): Boolean

    fun isFolder(path: String): Boolean
}

internal object FileSystemPathFacts : PathFacts {
    override fun exists(path: String): Boolean = File(path).exists()

    override fun isFolder(path: String): Boolean = File(path).isDirectory
}
