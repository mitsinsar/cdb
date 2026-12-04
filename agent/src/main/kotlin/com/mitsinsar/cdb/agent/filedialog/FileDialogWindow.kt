package com.mitsinsar.cdb.agent.filedialog

import java.awt.FileDialog
import java.awt.Window

internal fun isFileDialog(window: Window): Boolean = window is FileDialog
