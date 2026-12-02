@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.protocol.tree.UiNode

fun openActionsMenu(app: SampleAppProcess): UiNode = openLayer(app, ACTIONS_TEXT, RENAME_ITEM)

fun openRemoveDialog(app: SampleAppProcess): UiNode = openLayer(app, REMOVE_ITEM_TEXT, REMOVE_DIALOG_TITLE)

private fun openLayer(
    app: SampleAppProcess,
    opener: String,
    shownName: String,
): UiNode {
    awaitNamedNode(app, opener)
    app.client.send(tapText(opener))
    return awaitNamedNode(app, shownName)
}
