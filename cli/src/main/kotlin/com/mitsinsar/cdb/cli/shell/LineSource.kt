package com.mitsinsar.cdb.cli.shell

internal fun interface LineSource {
    fun readLine(): String?
}

internal fun systemLineSource(): LineSource {
    val reader by lazy { System.`in`.bufferedReader(Charsets.UTF_8) }
    return LineSource { reader.readLine() }
}
