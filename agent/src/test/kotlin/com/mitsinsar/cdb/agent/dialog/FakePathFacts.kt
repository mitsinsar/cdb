package com.mitsinsar.cdb.agent.dialog

internal class FakePathFacts(
    private val files: Set<String> = emptySet(),
    private val folders: Set<String> = emptySet(),
) : PathFacts {
    override fun exists(path: String): Boolean = path in files || path in folders

    override fun isFolder(path: String): Boolean = path in folders
}
