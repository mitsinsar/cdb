package com.mitsinsar.cdb.cli.clipboard

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.ClipboardText

internal class ClipboardCommand : CliktCommand(name = "clipboard") {
    override fun help(context: Context): String = ClipboardText.CLIPBOARD_HELP

    override fun helpEpilog(context: Context): String = ClipboardText.CLIPBOARD_EXAMPLE

    override fun run() = Unit
}
