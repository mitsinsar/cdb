package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.protocol.window.WindowInfo

internal fun relativePathText(path: String): String = "Paths must be absolute: $path"

internal fun missingFileText(path: String): String = "No file at $path"

internal fun missingFolderText(
    folder: String,
    title: String,
): String = "No folder $folder for \"$title\""

internal fun tooManyPathsText(
    title: String,
    count: Int,
): String = "\"$title\" takes one file; got $count"

internal fun notAFileDialogText(window: WindowInfo): String =
    "Window ${window.index} \"${window.title}\" is not a file dialog"
