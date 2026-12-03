package com.mitsinsar.cdb.protocol.tree

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

internal fun WindowTree.toJsonObject(): JsonObject =
    jsonObject("index" to index.toJson(), "title" to title.toJson(), "root" to root.toJsonObject())

internal fun FieldReader.readWindowTree(): WindowTree =
    WindowTree(int("index"), string("title"), child("root").readUiNode())
