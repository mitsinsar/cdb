@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Files
import java.nio.file.Path

private const val MENU_BAR_PROPERTY = "cdb.sample.menuBar"
private const val MENU_READY_TIMEOUT_MS = 10_000L
private const val SECOND_LINE_CHECK_MS = 1_000L

fun invokedItemOf(result: ClientResult): MenuEntry? = (successOf(result) as? CommandResult.MenuInvoked)?.item

fun menuBarOptions(jvmArguments: List<String> = emptyList()): SampleAppOptions =
    SampleAppOptions(systemProperties = mapOf(MENU_BAR_PROPERTY to "true"), jvmArguments = jvmArguments)

fun awaitMenus(app: SampleAppProcess): List<MenuEntry> {
    val menus =
        awaitValue(MENU_READY_TIMEOUT_MS) {
            (successOf(app.client.send(Command.ListMenu(window = null))) as? CommandResult.MenuList)?.menus
        }
    return checkNotNull(menus) { "The sample showed no menu bar within $MENU_READY_TIMEOUT_MS ms" }
}

fun hasSecondLine(
    app: SampleAppProcess,
    line: String,
): Boolean = awaitCondition(SECOND_LINE_CHECK_MS) { lineCount(app, line) > 1 }

fun lineCount(
    app: SampleAppProcess,
    line: String,
): Int = Files.readAllLines(app.stdoutFile).count { output -> output == line }

fun <T> withMenuBar(
    sample: SampleAppBuild,
    cdbHome: Path,
    action: (SampleAppProcess) -> T,
): T =
    SampleAppProcess.start(sample, cdbHome, menuBarOptions()).use { app ->
        app.awaitReady()
        action(app)
    }
