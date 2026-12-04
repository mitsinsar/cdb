package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.cli.isMacOs

internal fun panelNoteFor(osName: String): String = if (isMacOs(osName)) MAC_PANEL_NOTE else OTHER_PANEL_NOTE
