package com.mitsinsar.cdb.agent.dialog

import java.io.File

private val fileSystemRoot = File(File.separator).absoluteFile

// An absolute path on every platform: under / on macOS and Linux, under the current drive on Windows.
internal fun absoluteTestPath(vararg names: String): String =
    names.fold(fileSystemRoot) { folder, name -> File(folder, name) }.path
