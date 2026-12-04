package com.mitsinsar.cdb.protocol.tree

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalBoolean
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue

internal fun WindowTree.toJsonObject(): JsonObject =
    jsonObject(
        "index" to index.toJson(),
        "title" to title.toJson(),
        "root" to root.toJsonObject(),
        "isFileDialog" to fileDialogJson(),
    )

private fun WindowTree.fileDialogJson(): JsonValue? = if (isFileDialog) isFileDialog.toJson() else null

internal fun FieldReader.readWindowTree(): WindowTree =
    WindowTree(
        index = int("index"),
        title = string("title"),
        root = child("root").readUiNode(),
        isFileDialog = optionalBoolean("isFileDialog") ?: false,
    )
