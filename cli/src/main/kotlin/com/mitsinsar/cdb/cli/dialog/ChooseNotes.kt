package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun chooseNotes(
    chosen: CommandResult.FileDialogChosen,
    osName: String,
): List<String> = listOfNotNull(panelNoteFor(osName), FILES_NOT_SET_NOTE.takeUnless { chosen.areFilesSet })
