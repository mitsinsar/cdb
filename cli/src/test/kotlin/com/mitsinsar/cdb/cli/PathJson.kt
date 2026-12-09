package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import java.nio.file.Path

internal fun jsonTextOf(path: Path): String = JsonString(path.toString()).toJsonText()
