package com.mitsinsar.cdb.cli.dialog

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context

internal class DialogCommand : CliktCommand(name = "dialog") {
    override fun help(context: Context): String = FileDialogText.DIALOG_HELP

    override fun helpEpilog(context: Context): String = FileDialogText.DIALOG_EXAMPLE

    override fun run() = Unit
}
