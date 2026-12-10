@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.window.WindowInfo

fun listWindows(app: SampleAppProcess): List<WindowInfo> =
    (successOf(app.client.send(Command.ListWindows)) as? CommandResult.WindowList)?.windows.orEmpty()
