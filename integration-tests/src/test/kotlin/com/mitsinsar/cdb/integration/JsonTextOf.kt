package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText

fun jsonTextOf(value: Any): String = JsonString(value.toString()).toJsonText()
