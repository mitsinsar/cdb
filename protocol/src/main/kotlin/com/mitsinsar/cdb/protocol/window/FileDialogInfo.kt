package com.mitsinsar.cdb.protocol.window

data class FileDialogInfo(
    val mode: FileDialogMode,
    val directory: String?,
    val file: String?,
    val allowsSeveral: Boolean,
)

enum class FileDialogMode { OPEN, SAVE, UNKNOWN }
