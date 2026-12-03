package com.mitsinsar.cdb.cli.launch.bundle

internal const val MAC_APP_SUFFIX = ".app"
internal const val WINDOWS_LAUNCHER_SUFFIX = ".exe"

private val MAC_APP_FOLDER_ENDS = listOf("$MAC_APP_SUFFIX/", "$MAC_APP_SUFFIX\\")

internal fun looksLikePackagedApp(word: String): Boolean {
    if (word.endsWith(MAC_APP_SUFFIX, ignoreCase = true)) return true
    if (word.endsWith(WINDOWS_LAUNCHER_SUFFIX, ignoreCase = true)) return true
    return MAC_APP_FOLDER_ENDS.any { folderEnd -> word.contains(folderEnd, ignoreCase = true) }
}
