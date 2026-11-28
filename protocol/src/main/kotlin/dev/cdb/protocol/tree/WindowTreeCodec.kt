package dev.cdb.protocol.tree

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

internal fun WindowTree.toJsonObject(): JsonObject =
    jsonObject("index" to index.toJson(), "title" to title.toJson(), "root" to root.toJsonObject())

internal fun FieldReader.readWindowTree(): WindowTree =
    WindowTree(int("index"), string("title"), child("root").readUiNode())
