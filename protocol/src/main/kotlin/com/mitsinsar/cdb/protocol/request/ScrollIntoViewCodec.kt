package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.optionalBoolean
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonValue

internal const val SCROLL_INTO_VIEW_FIELD = "scrollIntoView"

internal fun Boolean.toScrollIntoViewJson(): JsonValue? = takeIf { isScrolling -> !isScrolling }?.toJson()

internal fun FieldReader.readScrollIntoView(): Boolean = optionalBoolean(SCROLL_INTO_VIEW_FIELD) ?: true
